package org.happysanta.gd.Menu.Views;

import android.content.Context;
import android.content.ContextWrapper;
import org.happysanta.gd.GDActivity;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import org.happysanta.gd.Game.Bitmap;
import org.happysanta.gd.Global;

import static org.happysanta.gd.Helpers.getDp;
import static org.happysanta.gd.Helpers.isSDK11OrHigher;
import static org.happysanta.gd.Helpers.logDebug;

public class MenuHelmetView extends View {

	protected static final int WIDTH = 8;
	protected static final int HEIGHT = 8;
	/*protected static final int PADDING_LEFT = 0;
	protected static final int PADDING_TOP = 5;
	protected static final int PADDING_RIGHT = 5;
	protected static final int PADDING_BOTTOM = 0;*/

	private int angle = 0;
	private long angleLastMs = 0;
	protected static final int angleInterval = 50;
	protected static final int angleDelta = 10;

	protected volatile boolean show = false;
	protected boolean _setMeasuredHeight = false;
	protected final Bitmap helmet = Bitmap.get(Bitmap.HELMET);
	private final Rect helmetSource=new Rect(0,0,helmet.getWidth(),helmet.getHeight());
	private final RectF helmetDestination=new RectF();
	private final HelmetSelection<MenuHelmetView> selection;

	private static HelmetSelection<MenuHelmetView> selectionFor(Context context){
		while(context!=null){
			if(context instanceof GDActivity)return ((GDActivity)context).getHelmetSelection();
			if(!(context instanceof ContextWrapper))break;
			Context base=((ContextWrapper)context).getBaseContext();
			if(base==context)break;
			context=base;
		}
		return new HelmetSelection<>();
	}

	public MenuHelmetView(Context context) {
		super(context);
		selection=selectionFor(context);
	}

	public MenuHelmetView(Context context, AttributeSet attributeSet) {
		super(context, attributeSet);
		selection=selectionFor(context);
	}

	@Override
	public void onDraw(Canvas canvas) {
		canvas.save();
		canvas.scale(Global.density, Global.density);

		drawHelmet(canvas);

		canvas.restore();
		if(show&&isAttachedToWindow()&&isShown()&&getWindowVisibility()==VISIBLE)
			postInvalidateDelayed(angleInterval);
	}

	@Override protected void onAttachedToWindow(){
		super.onAttachedToWindow();
		if(show)invalidate();
	}

	@Override protected void onWindowVisibilityChanged(int visibility){
		super.onWindowVisibilityChanged(visibility);
		if(visibility==VISIBLE&&show)invalidate();
	}

	protected void drawHelmet(Canvas canvas) {
		if (show) {
			long ms = android.os.SystemClock.elapsedRealtime();
			if (angleLastMs == 0 || ms - angleLastMs >= angleInterval) {
				angle += angleDelta;
				if (angle >= 360) angle -= 360;
				angleLastMs = ms;
			}

			int y = getScaledHeight() / 2 - helmet.getHeightDp() / 2;

			canvas.save();
			canvas.rotate(angle, helmet.getWidthDp() / 2, y + helmet.getHeightDp() / 2);
			helmetDestination.set(0,y,helmet.getWidthDp(),y+helmet.getHeightDp());
			canvas.drawBitmap(helmet.bitmap,helmetSource,helmetDestination,null);
			canvas.restore();
		}
	}

	@Override
	protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
		super.onMeasure(widthMeasureSpec, heightMeasureSpec);
		int width = MeasureSpec.getSize(getDp(WIDTH * 2.2f));
		int height = heightMeasureSpec;
		if (_setMeasuredHeight)
			height = MeasureSpec.getSize(getDp(HEIGHT * 2.2f));
		else if (!isSDK11OrHigher()) {
			height = MeasureSpec.getSize(getDp(HEIGHT * 4.5f));
		}
		setMeasuredDimension(width, height);
	}

	public void setShow(boolean show) {
		setShow(show, true);
	}

	public void setShow(boolean show, boolean checkLast) {
		selection.set(this,show,checkLast,MenuHelmetView::setHelmetVisible);
	}

	private void setHelmetVisible(boolean visible){
		if(show==visible)return;
		show=visible;
		// Selection may be published by the game/menu worker.
		postInvalidate();
	}

	protected int getScaledHeight() {
		return Math.round(getHeight() / Global.density);
	}

	public void setMeasuredHeight(boolean setMeasuredHeight) {
		this._setMeasuredHeight = setMeasuredHeight;
	}

}
