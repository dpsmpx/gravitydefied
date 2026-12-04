package org.happysanta.gd.Menu;

import android.content.Context;
import android.os.AsyncTask;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import org.happysanta.gd.GDActivity;
import org.happysanta.gd.Menu.Views.MenuLinearLayout;
import org.happysanta.gd.R;
import org.happysanta.gd.Storage.Level;
import org.happysanta.gd.Storage.LevelsManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Vector;

import static org.happysanta.gd.Helpers.getGDActivity;
import static org.happysanta.gd.Helpers.getGDView;
import static org.happysanta.gd.Helpers.getGameMenu;
import static org.happysanta.gd.Helpers.getLevelsManager;
import static org.happysanta.gd.Helpers.logDebug;

public class LevelsMenuScreen extends MenuScreen {

	enum Statuses {NORMAL, DOWNLOADING, ERROR}

	protected final static int ERROR_COLOR = 0xff777777;

	protected Statuses status = Statuses.NORMAL;
	protected int savedScrollY = 0;

	protected Vector elements;
	protected ArrayList<Level> levels;

	protected FrameLayout progressWrap;
	protected ProgressBar progressBar;

	protected MenuLinearLayout listLayout;
	protected TextMenuElement errorText;
	protected AsyncAddElements addElements = null;
	protected boolean leftFromScreen = false;
	protected final GDActivity listActivity;
	private boolean retired;
	protected String getString(int resource){return listActivity.getString(resource);}
	protected String[] getStringArray(int resource){return listActivity.getResources().getStringArray(resource);}

	public LevelsMenuScreen(String title, MenuScreen navTarget) {
		super(title, navTarget);
		listActivity=ownerActivity;

		elements = new Vector();
		levels = new ArrayList<>();

		Context context = ownerActivity;

		// Create progress
		progressWrap = new FrameLayout(context);
		progressWrap.setLayoutParams(new LinearLayout.LayoutParams(
				FrameLayout.LayoutParams.MATCH_PARENT,
				FrameLayout.LayoutParams.MATCH_PARENT
		));

		progressBar = new ProgressBar(context);
		progressBar.setIndeterminate(true);

		// Create error
		errorText = new TextMenuElement(listActivity,getString(R.string.download_error));
		TextView errorTextView = (TextView) errorText.getView();

		errorTextView.setTextColor(ERROR_COLOR);
		errorTextView.setLayoutParams(new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT,
				LinearLayout.LayoutParams.MATCH_PARENT
		));
		errorTextView.setGravity(Gravity.CENTER);

		listLayout = new MenuLinearLayout(context);
		listLayout.setOrientation(LinearLayout.VERTICAL);
		listLayout.setLayoutParams(new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT,
				LinearLayout.LayoutParams.MATCH_PARENT
		));

		layout.addView(listLayout);

		// List view
		// listView = new ListView(context);
		/*listView.setLayoutParams(new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT,
				LinearLayout.LayoutParams.WRAP_CONTENT
		));*/

		// adapter = new LevelsAdapter(context, levels);
		// listView.setAdapter(adapter);

		// layout.addView(listView);
	}

	public int addListItem(MenuElement item) {
		elements.addElement(item);
		listLayout.addView(item.getView());

		if (item instanceof ClickableMenuElement)
			((ClickableMenuElement) item).setOnHighlightListener(this);

		return elements.size() - 1;
	}

	public void setStatus(Statuses status) {
		this.status = status;

		if(listActivity.canPublishUi()&&listActivity.gameView!=null)listActivity.gameView.postInvalidate();
	}

	protected void clearList() {
		elements.removeAllElements();
		levels.clear();
		listLayout.removeAllViews();
		lastHighlighted = null;
		selectedIndex = -1;
		// System.gc();
	}

	protected void showError(String error) {
		hideLoading();
		clearList();
		errorText.setText(error);
		addListItem(errorText);

		setStatus(Statuses.ERROR);
	}

	protected void showLoading() {
		// clearList();

		if (elements.isEmpty()) {
			if(progressWrap.getParent()==listLayout)return;
			if (progressBar.getParent() == listLayout) {
				listLayout.removeView(progressBar);
			} else if (progressBar.getParent() != progressWrap) {
				progressWrap.addView(progressBar, new FrameLayout.LayoutParams(
						FrameLayout.LayoutParams.WRAP_CONTENT,
						FrameLayout.LayoutParams.WRAP_CONTENT,
						Gravity.CENTER_HORIZONTAL | Gravity.CENTER_VERTICAL
				));
			}

			listLayout.addView(progressWrap);
		} else {
			if (progressBar.getParent() == progressWrap) {
				hideLoading();
				progressWrap.removeView(progressBar);
			}
			if (progressBar.getParent() != listLayout) {
				listLayout.addView(progressBar, new LinearLayout.LayoutParams(
						LinearLayout.LayoutParams.MATCH_PARENT,
						LinearLayout.LayoutParams.WRAP_CONTENT,
						Gravity.CENTER_HORIZONTAL
				));
			}
		}

		// setStatus(Statuses.DOWNLOADING);
	}

	protected void hideLoading() {
		if (progressBar.getParent() == listLayout) {
			listLayout.removeView(progressBar);
		} else if (progressBar.getParent() == progressWrap) {
			// progressWrap.setVisibility(GameView.GONE);
			listLayout.removeView(progressWrap);
		}
	}

	public void highlightFirstElement() {
		for (int i = 0; i < elements.size(); i++) {
			if (elements.elementAt(i) instanceof LevelMenuElement) {
				highlightElementAt(i);
				break;
			}
		}
	}

	public void highlightElementAt(int index) {
		LevelMenuElement item = null;
		try {
			item = (LevelMenuElement) elements.elementAt(index);
		} catch (Exception e) {
			e.printStackTrace();
			return;
		}

		item.showHelmet();
		lastHighlighted = item;
		selectedIndex = index;
	}

	protected void load() {
		loadLevels();
	}

	/** A retained detail screen belongs to exactly one live list. */
	protected boolean isLiveList(){
		Menu owner=listActivity.menu;
		if(retired||!listActivity.ownsLiveUi()||owner==null||
				!listActivity.isMenuShown()||(owner.managerInstalledScreen!=this&&owner.managerDownloadScreen!=this))return false;
		MenuScreen screen=owner.getCurrentMenu();
		return screen==this||(screen!=null&&screen==owner.levelScreen&&screen.getNavTarget()==this);
	}

	/** Called before replacing the menu graph or destroying its Activity. */
	public final void retire(){
		if(retired)return;
		retired=true;
		onHide(null);
	}

	protected void loadLevels() {

	}

	@Override
	public void onShow() {
		super.onShow();
		GDActivity activity = ownerActivity;

		if (leftFromScreen) {
			clearList();
			leftFromScreen = false;
		}

		switch (status) {
			case DOWNLOADING:
				break;

			case NORMAL:
				if (elements.isEmpty()) {
					load();
				}
				break;
		}

		if (lastHighlighted != null) {
			lastHighlighted.showHelmet();
		}

		if (savedScrollY != 0) {
			activity.scrollView.scrollTo(0, savedScrollY);
		}
	}

	@Override
	public void onHide(MenuScreen newMenu) {
		super.onHide(newMenu);
		GDActivity activity = listActivity;
		Menu owner=activity.menu;

		if (newMenu==null||owner==null||newMenu!=owner.levelScreen||newMenu.getNavTarget()!=this) {
			if (addElements != null) {
				addElements.cancel(true);
				addElements = null;
			}

			savedScrollY = 0;
			status = Statuses.NORMAL;

			hideLoading();
			clearList();

			leftFromScreen = true;
		} else {
			savedScrollY = activity.scrollView.getScrollY();
		}
	}

	protected boolean hideDate() {
		return false;
	}

	protected LevelsMenuScreen getThis() {
		return this;
	}

	public void reloadLevels() {
		if (addElements != null) {
			addElements.cancel(true);
			addElements = null;
		}

		hideLoading();
		clearList();
		setStatus(Statuses.NORMAL);
		loadLevels();
	}

	public LevelMenuElement getElementByLevelId(long id, long apiId) {
		for (Object _el : elements) {
			if(!(_el instanceof LevelMenuElement))continue;
			LevelMenuElement el = (LevelMenuElement) _el;

			if ((id > 0 && el.level.getId() == id) || apiId > 0 && el.level.getApiId() == apiId)
				return el;
		}

		return null;
	}

	public void deleteElement(LevelMenuElement el) {
		int index=elements.indexOf(el);
		if(index<0)return;
		listLayout.removeView(el.getView());
		elements.remove(el);
		levels.remove(el.level);

		if(el==lastHighlighted){
			lastHighlighted=null;
			selectedIndex=-1;
			if(!elements.isEmpty())highlightElementAt(Math.max(0,index-1));
		}else if(index<selectedIndex){
			selectedIndex--;
		}
	}

	@Override
	public void performAction(int k) {
		logDebug("LevelsMenuScreen.performAction: k = " + k);
		int from = 0;
		switch (k) {
			default:
				if (selectedIndex != -1) {
					for (int i = selectedIndex; i < elements.size(); i++) {
						MenuElement item;
						if ((item = (MenuElement) elements.elementAt(i)) != null && item.isSelectable()) {
							item.performAction(k);
							return;
						}
					}
				}
				break;

			case KEY_UP:
				if (selectedIndex > 0) {
					from = selectedIndex - 1;
				} else {
					from = elements.size() - 1;
				}

				for (int i = from; i >= 0; i--) {
					MenuElement el = (MenuElement) elements.elementAt(i);
					if (!(el instanceof LevelMenuElement)) {
						continue;
					}

					highlightElementAt(i);
					scrollToItem(el);
					break;
				}
				break;

			case KEY_DOWN:
				if (selectedIndex < elements.size() - 1) {
					from = selectedIndex + 1;
				} else {
					from = 0;
				}

				for (int i = from; i < elements.size(); i++) {
					MenuElement el = (MenuElement) elements.elementAt(i);
					if (!(el instanceof LevelMenuElement)) {
						continue;
					}

					highlightElementAt(i);
					scrollToItem(el);
					break;
				}
				break;
		}
	}

	protected void scrollToItem(int index) {
		LevelMenuElement el = (LevelMenuElement) elements.elementAt(index);
		// logDebug(el);
		scrollToItem(el);
	}

	/** Read metadata off-main; create/attach views only in bounded main-thread batches.
	 * The task identity remains current until the final batch is rendered. */
	protected class AsyncAddElements extends AsyncTask<Level[], Void, Void> {
		private static final int BATCH_SIZE=12;
		private final GDActivity activity=ownerActivity;
		private final LevelsManager manager=activity.levelsManager;
		private final Handler main=new Handler(Looper.getMainLooper());
		private final boolean checkInstalled=getThis() instanceof DownloadLevelsMenuScreen;
		private final boolean checkActive=getThis() instanceof InstalledLevelsMenuScreen;
		private Level[] rows;
		private HashMap<Long,Long> installed;
		private long activeId;
		private int cursor;
		private boolean failed;

		@Override
		protected Void doInBackground(Level[]... params){
			rows=params[0];
			try{
				if(checkInstalled){
					ArrayList<Long> ids=new ArrayList<>();
					for(Level row:rows){if(isCancelled())return null;ids.add(row.getApiId());}
					installed=manager.findInstalledLevels(ids);
				}
				if(checkActive)activeId=manager.getCurrentId();
			}catch(RuntimeException e){failed=true;}
			return null;
		}
		private boolean current(){
			return addElements==this&&!isCancelled()&&isLiveList()&&activity.levelsManager==manager;
		}
		@Override protected final void onPostExecute(Void ignored){
			if(!current())return;
			if(failed||rows==null){
				addElements=null;
				showError(getString(R.string.download_error));
				onRendered(false);
				return;
			}
			renderBatch();
		}
		private void renderBatch(){
			if(!current())return;
			int end=Math.min(rows.length,cursor+BATCH_SIZE);
			while(cursor<end){
				Level row=rows[cursor++];
				boolean alreadyInstalled=checkInstalled&&installed!=null&&installed.containsKey(row.getApiId());
				if(alreadyInstalled)row.setId(installed.get(row.getApiId()));
				LevelMenuElement el=new LevelMenuElement(row,getThis());
				if(hideDate())el.setShowDate(false);
				if(alreadyInstalled)el.setInstalled(true);
				boolean active=checkActive&&row.getId()==activeId;
				if(active)el.setActive(true);
				int index=addListItem(el);
				levels.add(row);
				if(lastHighlighted==null||active)highlightElementAt(index);
			}
			if(cursor<rows.length){main.postDelayed(this::renderBatch,16L);return;}
			addElements=null;
			onRendered(true);
		}
		protected void onRendered(boolean success){}
	}

}
