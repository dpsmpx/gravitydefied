package org.happysanta.gd.Menu;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;
import android.content.Context;

import org.happysanta.gd.Levels.LevelPackEditor.Point;
import org.happysanta.gd.Levels.EditorGeometry;
import org.happysanta.gd.Levels.LevelPackEditor.Track;

public class MapEditorView extends View {

    public static final int MODE_SELECT = 0;
    public static final int MODE_ADD = 1;
    public static final int MODE_DELETE = 2;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    // Reused bounded buffer; drawPoints uses round caps for circular handles.
    private final float[] pointBatch=new float[512];

    private final Track track;
    private final org.happysanta.gd.GamePalette palette;
    private final java.util.function.IntUnaryOperator pointX,pointY;
    private boolean orderedX;
    private int mode = MODE_SELECT;
    private int selectedIndex = -1;

    private float zoom = 4f;
    private float centerX;
    private float centerY;
    private float lastX;
    private float lastY;
    private float pinchDistance;
    private float pinchWorldX;
    private float pinchWorldY;
    private boolean movingPoint;
    private boolean multiTouch;
    private float downX, downY;
    private int[] dragBefore;
    private final org.happysanta.gd.Levels.EditorHistory history = new org.happysanta.gd.Levels.EditorHistory(32);
    private static final int COORD_LIMIT = org.happysanta.gd.Levels.EditorGeometry.LIMIT, MAX_POINTS = 32767;
    private int anchor=-1, snapGrid=0;
    private int[] clipboard;

    public MapEditorView(org.happysanta.gd.GDActivity context, Track track) {
        super(context);
        this.track = track;
        palette=context.palette();
        pointX=i->this.track.points.get(i).x;
        pointY=i->this.track.points.get(i).y;
        checkOrder();

        gridPaint.setColor(palette.grid);
        gridPaint.setStrokeWidth(1f);
        axisPaint.setColor(palette.axis);
        axisPaint.setStrokeWidth(2f);

        trackPaint.setColor(palette.editorTrack);
        trackPaint.setStrokeWidth(4f);
        trackPaint.setStyle(Paint.Style.STROKE);

        pointPaint.setColor(palette.dark() ? palette.text : 0xff555555);
        selectedPaint.setColor(0xffd32f2f);
        pointPaint.setStrokeWidth(12f);
        selectedPaint.setStrokeWidth(18f);
        pointPaint.setStrokeCap(Paint.Cap.ROUND);
        selectedPaint.setStrokeCap(Paint.Cap.ROUND);
        markerPaint.setColor(0xff2e7d32);

        markerTextPaint.setColor(0xffffffff);
        markerTextPaint.setTextSize(20f);
        markerTextPaint.setTextAlign(Paint.Align.CENTER);

        setFocusable(true);
    }

    private void checkOrder(){
        orderedX=track!=null&&EditorGeometry.strictlyIncreasingX(track.points.size(),pointX);
    }
    private int firstAt(float x){
        return orderedX?EditorGeometry.lowerBoundX(track.points.size(),pointX,x):0;
    }
    private int afterAt(float x){
        return orderedX?EditorGeometry.upperBoundX(track.points.size(),pointX,x):track.points.size();
    }

    public void setMode(int mode) {
        finishDrag(false);
        this.mode = mode;
        movingPoint = false;
        invalidate();
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    // Include all marker fields and selected point so history restores the entire edit.
    private int[] snapshot() {
        int[] s = new int[8 + track.points.size() * 2];
        s[0]=track.startIndex; s[1]=track.finishIndex; s[2]=track.startX; s[3]=track.startY;
        s[4]=track.finishX; s[5]=track.finishY; s[6]=selectedIndex; s[7]=anchor;
        for (int i=0;i<track.points.size();i++) {
            s[8+2*i]=track.points.get(i).x; s[9+2*i]=track.points.get(i).y;
        }
        return s;
    }
    private void restore(int[] s) {
        if (s == null) return;
        track.startIndex=s[0]; track.finishIndex=s[1]; track.startX=s[2]; track.startY=s[3];
        track.finishX=s[4]; track.finishY=s[5]; selectedIndex=s[6]; anchor=s[7];
        int count=(s.length-8)/2;
        int common=Math.min(count,track.points.size());
        for(int i=0;i<common;i++){
            Point p=track.points.get(i);p.x=s[8+2*i];p.y=s[9+2*i];
        }
        while(track.points.size()>count)track.points.remove(track.points.size()-1);
        for(int i=common;i<count;i++)track.points.add(new Point(s[8+2*i],s[9+2*i]));
        checkOrder();
        invalidate();
    }
    private int stateValue(int i){
        switch(i){
            case 0:return track.startIndex;
            case 1:return track.finishIndex;
            case 2:return track.startX;
            case 3:return track.startY;
            case 4:return track.finishX;
            case 5:return track.finishY;
            case 6:return selectedIndex;
            case 7:return anchor;
            default:
                int index=i-8;
                Point p=track.points.get(index/2);
                return (index&1)==0?p.x:p.y;
        }
    }
    private void record(int[] before) { history.record(before,8+2*track.points.size(),this::stateValue); }
    private void finishDrag(boolean cancel) {
        if (dragBefore != null) {
            if (cancel) restore(dragBefore); else record(dragBefore);
            dragBefore=null;
        }
        movingPoint=false;
    }
    public boolean undo() {
        finishDrag(false);
        if(!history.canUndo())return false;
        int[] s=history.undo(snapshot());
        if (s==null) return false;
        restore(s); return true;
    }
    public boolean redo() {
        finishDrag(false);
        if(!history.canRedo())return false;
        int[] s=history.redo(snapshot());
        if (s==null) return false;
        restore(s); return true;
    }
    public void setSelectedMarker(boolean start) {
        if (selectedIndex<0 || selectedIndex>=track.points.size()) return;
        if (start ? selectedIndex>=track.finishIndex : selectedIndex<=track.startIndex) return;
        finishDrag(false);
        int[] before=snapshot();
        if (start) {
            int clearance=track.startY-track.points.get(track.startIndex).y;
            track.startIndex=selectedIndex; track.startY=boundedCoordinate(track.points.get(selectedIndex).y+clearance);
        } else {
            int clearance=track.finishY-track.points.get(track.finishIndex).y;
            track.finishIndex=selectedIndex; track.finishY=boundedCoordinate(track.points.get(selectedIndex).y+clearance);
        }
        updateMarkers();
        record(before);
        invalidate();
    }
    private static int boundedCoordinate(float value) {
        return Math.max(-COORD_LIMIT,Math.min(COORD_LIMIT,Math.round(value)));
    }

    public int[] geometry() {
        int[] xy=new int[track.points.size()*2];
        for(int i=0;i<track.points.size();i++){xy[2*i]=track.points.get(i).x;xy[2*i+1]=track.points.get(i).y;}
        return xy;
    }
    private void replaceGeometry(int[] xy) {
        int count=xy.length/2,common=Math.min(count,track.points.size());
        for(int i=0;i<common;i++){
            Point p=track.points.get(i);p.x=xy[2*i];p.y=xy[2*i+1];
        }
        while(track.points.size()>count)track.points.remove(track.points.size()-1);
        track.points.ensureCapacity(count);
        for(int i=common;i<count;i++)track.points.add(new Point(xy[2*i],xy[2*i+1]));
        checkOrder();updateMarkers();invalidate();
    }
    public EditorGeometry.Validation validateGeometry(){
        return EditorGeometry.inspect(track.points.size(),pointX,pointY,
                track.startIndex,track.finishIndex,track.startY,track.finishY);
    }
    private int lo(){return anchor<0?selectedIndex:Math.min(anchor,selectedIndex);}
    private int hi(){return anchor<0?selectedIndex:Math.max(anchor,selectedIndex);}
    private boolean range(){return selectedIndex>=0&&lo()>=0&&hi()<track.points.size();}
    public boolean markRange(){if(selectedIndex<0)return false;anchor=selectedIndex;invalidate();return true;}
    public void clearRange(){anchor=-1;invalidate();}
    public boolean copyRange(){if(!range())return false;clipboard=EditorGeometry.copy(track.points.size(),pointX,pointY,lo(),hi());return clipboard!=null;}
    public int[] getClipboard(){return clipboard==null?null:clipboard.clone();}
    public void setClipboard(int[] value){clipboard=value==null?null:value.clone();}
    public boolean pasteRange(){
        if(!range()||clipboard==null)return false;
        int at=hi(), n=clipboard.length/2;
        int[] next=EditorGeometry.paste(geometry(),at,clipboard);
        if(next==null)return false;
        int[] before=snapshot();
        if(track.startIndex>at)track.startIndex+=n;
        if(track.finishIndex>at)track.finishIndex+=n;
        anchor=at+1;selectedIndex=at+n;
        replaceGeometry(next);record(before);return true;
    }
    public boolean transformRange(boolean mirror,boolean horizontal,int dx,int dy){
        if(!range())return false;
        int lo=lo(),hi=hi();
        int[] next=mirror?EditorGeometry.mirror(geometry(),lo,hi,horizontal):EditorGeometry.translate(geometry(),lo,hi,dx,dy);
        if(next==null)return false;
        // Markers retain their logical index and vertical clearance relative to terrain.
        int sy=track.startY-track.points.get(track.startIndex).y;
        int fy=track.finishY-track.points.get(track.finishIndex).y;
        long start=(long)next[2*track.startIndex+1]+sy,finish=(long)next[2*track.finishIndex+1]+fy;
        if(Math.abs(start)>COORD_LIMIT||Math.abs(finish)>COORD_LIMIT)return false;
        int[] before=snapshot();
        track.startY=(int)start;track.finishY=(int)finish;
        replaceGeometry(next);record(before);return true;
    }
    public boolean setMarkerHeights(int sy,int fy){
        if(Math.abs((long)sy)>COORD_LIMIT||Math.abs((long)fy)>COORD_LIMIT)return false;
        int[] before=snapshot();track.startY=sy;track.finishY=fy;record(before);invalidate();return true;
    }
    public void setGrid(int value){snapGrid=value;invalidate();}
    private int editCoordinate(float value){return EditorGeometry.snap(value,snapGrid);}
    public void zoomBy(float factor) {
        zoom = clamp(zoom * factor, 0.2f, 40f);
        invalidate();
    }

    public void fitTrack() {
        if (track == null || track.points.isEmpty() || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }

        int minX = track.points.get(0).x;
        int maxX = minX;
        int minY = track.points.get(0).y;
        int maxY = minY;

        for (Point point : track.points) {
            minX = Math.min(minX, point.x);
            maxX = Math.max(maxX, point.x);
            minY = Math.min(minY, point.y);
            maxY = Math.max(maxY, point.y);
        }

        float rangeX = Math.max(20f, maxX - minX);
        float rangeY = Math.max(20f, maxY - minY);
        float availableX = Math.max(100f, getWidth() - 80f);
        float availableY = Math.max(100f, getHeight() - 80f);

        zoom = clamp(Math.min(availableX / rangeX, availableY / rangeY), 0.2f, 20f);
        centerX = (minX + maxX) * 0.5f;
        centerY = (minY + maxY) * 0.5f;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        fitTrack();
    }

    private float worldX(float screenX) {
        return centerX + (screenX - getWidth() * 0.5f) / zoom;
    }

    private float worldY(float screenY) {
        return centerY - (screenY - getHeight() * 0.5f) / zoom;
    }

    private float screenX(float worldX) {
        return getWidth() * 0.5f + (worldX - centerX) * zoom;
    }

    private float screenY(float worldY) {
        return getHeight() * 0.5f - (worldY - centerY) * zoom;
    }

    private int hitPoint(float x, float y) {
        int best = -1;
        float bestDistanceSquared=26f*26f;
        int first=firstAt(worldX(x-27f)),end=afterAt(worldX(x+27f));
        for (int i=first;i<end;i++) {
            Point point = track.points.get(i);
            float dx = screenX(point.x) - x;
            float dy = screenY(point.y) - y;
            float distanceSquared=dx*dx+dy*dy;
            if(distanceSquared<=bestDistanceSquared){
                bestDistanceSquared=distanceSquared;
                best = i;
            }
        }
        return best;
    }

    private void addPointAt(float x, float y) {
        if (track.points.size() >= MAX_POINTS) return;
        int newX = editCoordinate(worldX(x));
        int newY = editCoordinate(worldY(y));

        int position=orderedX?EditorGeometry.lowerBoundX(track.points.size(),pointX,newX):0;
        if(!orderedX)while(position<track.points.size()&&track.points.get(position).x<newX)position++;

        long lower = position > 0 ? track.points.get(position - 1).x : -COORD_LIMIT - 1L;
        long upper = position < track.points.size() ? track.points.get(position).x : COORD_LIMIT + 1L;

        if (upper - lower <= 1) {
            return;
        }

        if (newX <= lower) {
            newX = (int) (lower + 1);
        }
        if (newX >= upper) {
            newX = (int) (upper - 1);
        }
        if (newX <= lower || newX >= upper) {
            return;
        }

        int[] before = snapshot();
        track.points.add(position, new Point(newX, newY));
        if(!orderedX)checkOrder();

        if (track.startIndex >= position) {
            track.startIndex++;
        }
        if (track.finishIndex >= position) {
            track.finishIndex++;
        }

        if (track.finishIndex <= track.startIndex) {
            track.startIndex = 0;
            track.finishIndex = track.points.size() - 1;
        }

        selectedIndex = position; anchor=-1;
        updateMarkers();
        record(before);
        invalidate();
    }

    private void deletePointAt(float x, float y) {
        int index = hitPoint(x, y);
        if (index < 0 || track.points.size() <= 2) {
            return;
        }

        int[] before = snapshot();
        int sy=track.startY-track.points.get(track.startIndex).y;
        int fy=track.finishY-track.points.get(track.finishIndex).y;
        boolean removedStart=index==track.startIndex, removedFinish=index==track.finishIndex;
        track.points.remove(index);
        if(!orderedX)checkOrder();

        if (track.startIndex == index) {
            track.startIndex = Math.max(0, index - 1);
        } else if (track.startIndex > index) {
            track.startIndex--;
        }

        if (track.finishIndex == index) {
            track.finishIndex = Math.min(track.points.size() - 1, index);
        } else if (track.finishIndex > index) {
            track.finishIndex--;
        }

        if (track.finishIndex <= track.startIndex) {
            track.startIndex = 0;
            track.finishIndex = track.points.size() - 1;
        }

        selectedIndex = Math.min(index, track.points.size() - 1); anchor=-1;
        updateMarkers();
        if(removedStart||track.startIndex==0&&before[0]>0)track.startY=boundedCoordinate(track.points.get(track.startIndex).y+sy);
        if(removedFinish||track.finishIndex==track.points.size()-1&&before[1]<before.length/2-5)track.finishY=boundedCoordinate(track.points.get(track.finishIndex).y+fy);
        record(before);
        invalidate();
    }

    private void moveSelectedPoint(float x, float y) {
        if (!movingPoint || selectedIndex < 0 || selectedIndex >= track.points.size()) {
            return;
        }

        int newX = editCoordinate(worldX(x));
        int newY = editCoordinate(worldY(y));

        if (selectedIndex > 0) {
            newX = Math.max(newX, track.points.get(selectedIndex - 1).x + 1);
        }
        if (selectedIndex + 1 < track.points.size()) {
            newX = Math.min(newX, track.points.get(selectedIndex + 1).x - 1);
        }

        Point point = track.points.get(selectedIndex);
        if(point.x==newX&&point.y==newY)return;
        if(dragBefore==null)dragBefore=snapshot();
        int dy=newY-point.y;
        if(selectedIndex==track.startIndex)track.startY=boundedCoordinate(track.startY+dy);
        if(selectedIndex==track.finishIndex)track.finishY=boundedCoordinate(track.finishY+dy);
        point.x = newX;
        point.y = newY;
        if(!orderedX)checkOrder();
        updateMarkers();
        invalidate();
    }

    private void pan(float dx, float dy) {
        centerX -= dx / zoom;
        centerY += dy / zoom;
        invalidate();
    }

    private void updateMarkers() {
        if (track.points.isEmpty()) {
            return;
        }

        track.startIndex = Math.max(0, Math.min(track.startIndex, track.points.size() - 1));
        track.finishIndex = Math.max(0, Math.min(track.finishIndex, track.points.size() - 1));

        if (track.finishIndex <= track.startIndex) {
            track.finishIndex = track.points.size() - 1;
        }

        track.startX = track.points.get(track.startIndex).x;
        track.finishX = track.points.get(track.finishIndex).x;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawColor(palette.surface);

        if (track == null || track.points.isEmpty()) {
            return;
        }

        drawGrid(canvas);

        int firstVisible=firstAt(worldX(-16f)),endVisible=afterAt(worldX(getWidth()+16f));
        // Include one neighbour on each side so a segment crossing the viewport
        // is preserved even if neither endpoint is visible.
        int pathStart=Math.max(0,firstVisible-1),pathEnd=Math.min(track.points.size(),endVisible+1);
        if(pathEnd-pathStart>=2){
            path.reset();
            Point first=track.points.get(pathStart);
            path.moveTo(screenX(first.x),screenY(first.y));
            for(int i=pathStart+1;i<pathEnd;i++){
                Point point=track.points.get(i);
                path.lineTo(screenX(point.x),screenY(point.y));
            }
            canvas.drawPath(path,trackPaint);
        }

        drawPointHandles(canvas,firstVisible,endVisible);

        drawMarker(canvas, track.startIndex, "S");
        drawMarker(canvas, track.finishIndex, "F");
    }

    private void drawPointHandles(Canvas canvas,int firstVisible,int endVisible){
        final boolean selectedRange=range();
        final int low=lo(),high=hi();
        int used=0;
        Paint batchPaint=null;
        for(int i=firstVisible;i<endVisible;i++){
            Point point=track.points.get(i);
            float x=screenX(point.x),y=screenY(point.y);
            if(x< -16f||x>getWidth()+16f||y< -16f||y>getHeight()+16f)continue;
            Paint paint=selectedRange&&i>=low&&i<=high?selectedPaint:pointPaint;
            // Keep the original draw order, including at the selection boundaries.
            if(used!=0&&(batchPaint!=paint||used==pointBatch.length)){
                canvas.drawPoints(pointBatch,0,used,batchPaint);
                used=0;
            }
            batchPaint=paint;
            pointBatch[used++]=x;pointBatch[used++]=y;
        }
        if(used!=0)canvas.drawPoints(pointBatch,0,used,batchPaint);
    }

    private void drawMarker(Canvas canvas, int index, String label) {
        if (index < 0 || index >= track.points.size()) {
            return;
        }

        Point point = track.points.get(index);
        float x = screenX(point.x);
        float y = screenY(point.y);
        canvas.drawCircle(x, y, 15f, markerPaint);
        canvas.drawText(label, x, y + 7f, markerTextPaint);
    }

    private void drawGrid(Canvas canvas) {
        int spacing = snapGrid>0 ? snapGrid : (zoom >= 8f ? 5 : 10);
        while (spacing*zoom<8f) spacing*=2;
        int firstX = floorTo(worldX(0), spacing);
        int lastX = ceilTo(worldX(getWidth()), spacing);
        int firstY = floorTo(worldY(getHeight()), spacing);
        int lastY = ceilTo(worldY(0), spacing);

        for (int x = firstX; x <= lastX; x += spacing) {
            float screen = screenX(x);
            canvas.drawLine(screen, 0, screen, getHeight(), gridPaint);
        }

        for (int y = firstY; y <= lastY; y += spacing) {
            float screen = screenY(y);
            canvas.drawLine(0, screen, getWidth(), screen, gridPaint);
        }

        canvas.drawLine(screenX(0), 0, screenX(0), getHeight(), axisPaint);
        canvas.drawLine(0, screenY(0), getWidth(), screenY(0), axisPaint);
    }

    private int floorTo(float value, int spacing) {
        return (int) Math.floor(value / spacing) * spacing;
    }

    private int ceilTo(float value, int spacing) {
        return (int) Math.ceil(value / spacing) * spacing;
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (track == null) {
            return true;
        }

        ViewParentCompat.disallowIntercept(this, true);

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                finishDrag(false);
                multiTouch = false;
                pinchDistance = 0f;
                downX = lastX = event.getX();
                downY = lastY = event.getY();

                if (mode == MODE_SELECT) {
                    selectedIndex = hitPoint(lastX, lastY);
                    movingPoint = selectedIndex >= 0;
                    // Capture history lazily on the first actual coordinate change.
                }
                invalidate();
                return true;

            case MotionEvent.ACTION_POINTER_DOWN:
                multiTouch = true;
                finishDrag(true);
                if (event.getPointerCount() >= 2) {
                    float x1 = event.getX(0);
                    float y1 = event.getY(0);
                    float x2 = event.getX(1);
                    float y2 = event.getY(1);
                    pinchDistance = distance(x1, y1, x2, y2);

                    float focusX = (x1 + x2) * 0.5f;
                    float focusY = (y1 + y2) * 0.5f;
                    pinchWorldX = worldX(focusX);
                    pinchWorldY = worldY(focusY);
                }
                return true;

            case MotionEvent.ACTION_MOVE:
                if (event.getPointerCount() >= 2 && pinchDistance > 0f) {
                    float x1 = event.getX(0);
                    float y1 = event.getY(0);
                    float x2 = event.getX(1);
                    float y2 = event.getY(1);
                    float currentDistance = distance(x1, y1, x2, y2);
                    float factor = currentDistance / pinchDistance;
                    zoom = clamp(zoom * factor, 0.2f, 40f);
                    pinchDistance = currentDistance;

                    float focusX = (x1 + x2) * 0.5f;
                    float focusY = (y1 + y2) * 0.5f;
                    float worldAfterX = worldX(focusX);
                    float worldAfterY = worldY(focusY);
                    centerX += pinchWorldX - worldAfterX;
                    centerY += pinchWorldY - worldAfterY;
                    invalidate();
                    return true;
                }

                if (multiTouch) return true;
                float x = event.getX();
                float y = event.getY();

                if (mode == MODE_SELECT && movingPoint) {
                    moveSelectedPoint(x, y);
                } else if (mode == MODE_SELECT && selectedIndex < 0) {
                    pan(x - lastX, y - lastY);
                }

                lastX = x;
                lastY = y;
                return true;

            case MotionEvent.ACTION_POINTER_UP:
                // Do not resume a one-finger edit after pinch.
                pinchDistance = 0f;
                return true;
            case MotionEvent.ACTION_UP:
                if (!multiTouch && distance(downX,downY,event.getX(),event.getY()) <=
                        android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
                    if (mode == MODE_ADD) addPointAt(event.getX(),event.getY());
                    else if (mode == MODE_DELETE) deletePointAt(event.getX(),event.getY());
                }
                finishDrag(false);
                pinchDistance = 0f;
                ViewParentCompat.disallowIntercept(this, false);
                return true;
            case MotionEvent.ACTION_CANCEL:
                finishDrag(true);
                pinchDistance = 0f;
                ViewParentCompat.disallowIntercept(this, false);
                return true;
        }

        return true;
    }

    private float distance(float x1, float y1, float x2, float y2) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    private static final class ViewParentCompat {
        private static void disallowIntercept(View view, boolean disallow) {
            if (view.getParent() != null) {
                view.getParent().requestDisallowInterceptTouchEvent(disallow);
            }
        }
    }
}
