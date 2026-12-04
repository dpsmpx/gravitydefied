package org.happysanta.gd.Menu;

import android.content.Context;
import android.text.Html;
import android.text.SpannableString;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import org.happysanta.gd.Callback;
import org.happysanta.gd.GDActivity;
import org.happysanta.gd.Global;
import org.happysanta.gd.Menu.Views.LevelNameLeadingMarginSpan2;
import org.happysanta.gd.Menu.Views.MenuImageView;
import org.happysanta.gd.Menu.Views.MenuLinearLayout;
import org.happysanta.gd.Menu.Views.MenuRelativeLayout;
import org.happysanta.gd.Menu.Views.MenuTextView;
import org.happysanta.gd.R;
import org.happysanta.gd.Storage.Level;
import org.happysanta.gd.Storage.LevelsManager;
import org.happysanta.gd.Storage.PackMetadata;

import static org.happysanta.gd.Helpers.getDp;
import static org.happysanta.gd.Helpers.getGDActivity;
import static org.happysanta.gd.Helpers.getGameMenu;
import static org.happysanta.gd.Helpers.getLevelsManager;
import static org.happysanta.gd.Helpers.getString;
import static org.happysanta.gd.Helpers.logDebug;
import static org.happysanta.gd.Helpers.showConfirm;

public class LevelMenuElement
		extends ClickableMenuElement
		implements MenuHandler {

	protected static final int PADDING_TOP = 7;
	protected static final int PADDING_BOTTOM = 7;
	protected static final int LEVEL_TEXT_SIZE = 16;
	protected static final int NAME_SIZE = 20;

	protected static final int INSTALLED_MARGIN = 15;
	protected static final int ACTIVE_MARGIN = 21;

	protected Level level;

	protected MenuTextView textView;
	protected MenuLinearLayout mainLayout;
	protected MenuRelativeLayout nameLayout;
	protected MenuTextView tracksCountTextView;
	protected MenuScreen screen;
	private Object detailToken;
	protected MenuImageView installedIcon = null;
	protected MenuImageView activeIcon = null;
	protected boolean installed = false;
	protected boolean active = false;
	protected boolean showDate = true;

	public LevelMenuElement() {
	}

	public LevelMenuElement(Level level, MenuScreen screen) {
		super(screen.ownerActivity);
		this.level = level;
		this.screen = screen;

		createAllViews();
	}

	@Override
	protected View createMainView() {
		Context context = elementOwner;

		mainLayout = new MenuLinearLayout(context);
		mainLayout.setOrientation(LinearLayout.VERTICAL);
		mainLayout.setPadding(0, getDp(PADDING_TOP), 0, getDp(PADDING_BOTTOM));

		nameLayout = new MenuRelativeLayout(context);
		// nameLayout.setOrientation(LinearLayout.HORIZONTAL);

		// Text
		textView = new MenuTextView(context);
		// textView.setText(level.getName());
		updateNameLine();
		textView.setTextColor(org.happysanta.gd.ThemeViews.menuText(elementOwner.palette()));
		textView.setTypeface(Global.robotoCondensedTypeface);
		textView.setTextSize(NAME_SIZE);
		textView.setLineSpacing(0f, 1.1f);
		textView.setLayoutParams(new ViewGroup.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT
		));
		textView.setPadding(0, getDp(PADDING_TOP), 0, 0);

		tracksCountTextView = new MenuTextView(context);
		tracksCountTextView.setTextSize(LEVEL_TEXT_SIZE);
		tracksCountTextView.setTypeface(Global.robotoCondensedTypeface);
		updateLevelsLine();

		nameLayout.addView(textView);
		mainLayout.addView(nameLayout);
		mainLayout.addView(tracksCountTextView);

		return mainLayout;
	}

	public void updateNameLine() {
		String name = level.getName() + (Global.DEBUG ? " (id" + level.getAnyId() + ")" : "");
		// if (!active) {
		int margin = 0;
		if (installed)
			margin = INSTALLED_MARGIN;
		else if (active)
			margin = ACTIVE_MARGIN;

		SpannableString ss = new SpannableString(name);
		ss.setSpan(new LevelNameLeadingMarginSpan2(1, installed || active ? getDp(margin) : 0), 0, ss.length(), 0);
		textView.setTextOnUiThread(ss);
		/*} else {
			textView.setTextOnUiThread(Html.fromHtml(String.format(getString(R.string.active_name_tpl), name)));
		}*/
	}

	public void updateLevelsLine() {
		if (showDate) {
			tracksCountTextView.setText(Html.fromHtml(String.format(getString(R.string.levels_count_tpl),
					level.getCountEasy() + " - " + level.getCountMedium() + " - " + level.getCountHard() + " - " + level.getCountEndless() + " - " + level.getCountEndless(), level.getShortAddedDate())));
		} else {
			tracksCountTextView.setText(level.getCountEasy() + " - " + level.getCountMedium() + " - " + level.getCountHard() + " - " + level.getCountEndless());
		}
	}

	@Override
	protected void onHighlightChanged() {
		if (installed && installedIcon != null) {
			installedIcon.setImageResource(isHighlighted ? R.drawable.ic_downloaded_selected : R.drawable.ic_downloaded);
		}
		if (active && activeIcon != null) {
			activeIcon.setImageResource(isHighlighted ? R.drawable.ic_installed_selected : R.drawable.ic_installed);
		}
	}

	@Override
	protected void createAllViews() {
		super.createAllViews();

		helmet.setMeasuredHeight(true);

		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT,
				LinearLayout.LayoutParams.WRAP_CONTENT
		);
		lp.setMargins(0, getDp(PADDING_TOP * 2 + 5), 0, 0);

		helmet.setLayoutParams(lp);
	}

	public void setInstalled(boolean installed) {
		this.installed = installed;
		if (installed) {
			if (installedIcon == null) {
				RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(
						RelativeLayout.LayoutParams.WRAP_CONTENT,
						RelativeLayout.LayoutParams.WRAP_CONTENT
				);
				// params.setMargins(0, getDp(PADDING_TOP * 2 + 2), getDp(7), 0);
				params.setMargins(0, getDp(PADDING_TOP * 2 + 2), 0, 0);

				installedIcon = new MenuImageView(elementOwner);
				installedIcon.setLayoutParams(params);
				installedIcon.setImageResource(R.drawable.ic_downloaded);
			}

			if (installedIcon.getParent() != nameLayout) {
				nameLayout.addView(installedIcon);
			}
		} else if (!installed && installedIcon != null && installedIcon.getParent() == nameLayout) {
			nameLayout.removeView(installedIcon);
		}

		updateNameLine();
	}

	public void setActive(boolean active) {
		this.active = active;
		if (active) {
			if (activeIcon == null) {
				RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(
						RelativeLayout.LayoutParams.WRAP_CONTENT,
						RelativeLayout.LayoutParams.WRAP_CONTENT
				);
				// params.setMargins(0, getDp(PADDING_TOP * 2 + 2), getDp(7), 0);
				params.setMargins(0, getDp(PADDING_TOP * 2 + 2), 0, 0);

				activeIcon = new MenuImageView(elementOwner);
				activeIcon.setLayoutParams(params);
				activeIcon.setImageResource(R.drawable.ic_installed);
			}

			if (activeIcon.getParent() != nameLayout) {
				nameLayout.addView(activeIcon);
			}
		} else if (!active && activeIcon != null && activeIcon.getParent() == nameLayout) {
			nameLayout.removeView(activeIcon);
		}

		updateNameLine();
	}

	public void setShowDate(boolean showDate) {
		this.showDate = showDate;
		updateLevelsLine();
	}

	private String getString(int resource){return elementOwner.getString(resource);}

	private boolean currentDetail(Menu menu,LevelsManager manager,Object token){
		return token!=null&&token==detailToken&&actionOwnerLive()&&elementOwner.isMenuShown()
				&&elementOwner.menu==menu&&elementOwner.levelsManager==manager
				&&menu.levelDetailToken==token&&menu.getCurrentMenu()==menu.levelScreen
				&&menu.levelScreen.getNavTarget()==screen;
	}

	@Override
	public void performAction(int k) {
		if (actionOwnerLive()&&!disabled&&elementOwner.menu!=null
				&&elementOwner.menu.getCurrentMenu()==screen&&k == MenuScreen.KEY_FIRE) {
			buildScreen();
		}
	}

	protected void buildScreen() {
		if(!actionOwnerLive()||elementOwner.menu==null)return;
		Menu menu = elementOwner.menu;
		MenuScreen screen = menu.levelScreen;
		LevelsManager levelsManager = elementOwner.levelsManager;
		final Object token=new Object();
		detailToken=token;
		menu.levelDetailToken=token;

		screen.clear();
		// System.gc();

		logDebug(level);

		screen.setNavTarget(this.screen);
		screen.setTitle(level.getName());

		if (!level.getAuthor().equals(""))
			screen.addItem(new BigTextMenuElement(elementOwner,Html.fromHtml(String.format(getString(R.string.author_tpl), Html.escapeHtml(level.getAuthor())))));
		if (level.getInstalledTs() > 0)
			screen.addItem(new BigTextMenuElement(elementOwner,Html.fromHtml(String.format(getString(R.string.installed_tpl), level.getFullInstalledDate()))));
		else if (level.getAddedTs() > 0)
			screen.addItem(new BigTextMenuElement(elementOwner,Html.fromHtml(String.format(getString(R.string.added_tpl), level.getFullAddedDate()))));
		screen.addItem(new BigTextMenuElement(elementOwner,Html.fromHtml(String.format(getString(R.string.tracks_tpl), level.getCountEasy() + " / " + level.getCountMedium() + " / " + level.getCountHard() + " / " + level.getCountEndless()))));
		screen.addItem(menu.createEmptyLine(true));

		if (!level.isInstalled()) {
			ActionMenuElement installAction = menu.createAction(ActionMenuElement.INSTALL);
			installAction.setText(String.format(
					getString(R.string.install_kb), level.getSizeKb()
			));
			installAction.setHandler(this);

			screen.addItem(installAction);
		} else {
			if (!level.isDefault()) {
				ActionMenuElement installed = new ActionMenuElement(elementOwner,getString(R.string.installed), null);
				installed.setDisabled(true);
				screen.addItem(installed);
			}

			if (level.getId() == levelsManager.getCurrentId()) {
				ActionMenuElement active = new ActionMenuElement(elementOwner,getString(R.string.active), null);
				active.setDisabled(true);
				screen.addItem(active);
			} else {
				ActionMenuElement loadAction = menu.createAction(ActionMenuElement.LOAD);
				loadAction.setHandler(this);
				screen.addItem(loadAction);
			}

			screen.addItem(new EditorActionMenuElement(elementOwner,getString(R.string.mrg_export), () -> {if(currentDetail(menu,levelsManager,token))elementOwner.openMrgExportPicker(level.getId(),level.getName());}));
			if(!level.isDefault())screen.addItem(new EditorActionMenuElement(elementOwner,getString(R.string.pack_edit_metadata),()->{if(currentDetail(menu,levelsManager,token))editMetadata();}));
			screen.addItem(new EditorActionMenuElement(elementOwner,getString(R.string.pack_find_duplicates),()->{if(currentDetail(menu,levelsManager,token))findDuplicates();}));

			if (!level.isDefault() && levelsManager.getCurrentId() != level.getId()) {
				ActionMenuElement deleteAction = menu.createAction(ActionMenuElement.DELETE);
				deleteAction.setText(getString(R.string.pack_archive));
				deleteAction.setHandler(this);

				screen.addItem(deleteAction);
			}
		}

		screen.addItem(menu.createAction(ActionMenuElement.BACK));

		if (menu.getCurrentMenu() != screen) {
			menu.setCurrentMenu(screen, false);
		} else {
			screen.highlightElement();
		}
	}

	private void editMetadata(){
		GDActivity gd=elementOwner;
		final long id=level.getId();
		final LevelsManager manager=gd.levelsManager;
		final Menu menu=elementOwner.menu;
		final Object token=detailToken;
		gd.runOnUiThread(()->{
			if(!currentDetail(menu,manager,token)||id<=1||gd.levelsManager!=manager)return;
			LinearLayout layout=new LinearLayout(gd);layout.setOrientation(LinearLayout.VERTICAL);
			int pad=getDp(16);layout.setPadding(pad,pad/2,pad,0);
			android.widget.EditText name=new android.widget.EditText(gd);
			name.setSingleLine(true);name.setHint(R.string.pack_name);
			name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(PackMetadata.MAX_LENGTH)});
			name.setText(level.getName());layout.addView(name);
			android.widget.EditText author=new android.widget.EditText(gd);
			author.setSingleLine(true);author.setHint(R.string.editor_author);
			author.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(PackMetadata.MAX_LENGTH)});
			author.setText(level.getAuthor());layout.addView(author);
			android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(gd).setTitle(R.string.pack_edit_metadata)
					.setMessage(R.string.pack_metadata_notice).setView(layout)
					.setPositiveButton(android.R.string.ok,null).setNegativeButton(android.R.string.cancel,null).create();
			dialog.setOnShowListener(ignored->dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
				final PackMetadata labels;
				try{labels=PackMetadata.of(name.getText().toString(),author.getText().toString());}
				catch(IllegalArgumentException e){name.setError(gd.getString(R.string.pack_metadata_invalid));return;}
				if(!currentDetail(menu,manager,token)||gd.levelsManager!=manager||level.getId()!=id){dialog.dismiss();return;}
				// A confirmed write is not cancellable once submitted.
				dialog.setCancelable(false);
				dialog.setCanceledOnTouchOutside(false);
				dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setEnabled(false);
				dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
				name.setEnabled(false);author.setEnabled(false);
				new android.os.AsyncTask<Void,Void,Boolean>(){
					@Override protected Boolean doInBackground(Void... unused){
						try{manager.renameInstalledPack(id,labels);return true;}
						catch(Exception e){return false;}
					}
					@Override protected void onPostExecute(Boolean success){
						if(!gd.ownsLiveUi()||!dialog.isShowing())return;
						if(!currentDetail(menu,manager,token)||gd.levelsManager!=manager){dialog.dismiss();return;}
						if(success){
							level.setName(labels.name);level.setAuthor(labels.author);
							updateNameLine();updateLevelsLine();dialog.dismiss();
							if(currentDetail(menu,manager,token)&&level.getId()==id)
								buildScreen();
						}else{
							dialog.setCancelable(true);
							dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setEnabled(true);
							dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
							name.setEnabled(true);author.setEnabled(true);
							name.setError(gd.getString(R.string.pack_metadata_failed));
						}
					}
				}.execute();
			}));
			dialog.show();
		});
	}
	private void findDuplicates(){
		GDActivity gd=elementOwner;final long id=level.getId();
		final Menu menu=gd.menu;
		final LevelsManager manager=gd.levelsManager;
		final Object token=detailToken;
		gd.runOnUiThread(()->{
			if(!currentDetail(menu,manager,token))return;
			android.app.ProgressDialog progress=android.app.ProgressDialog.show(gd,getString(R.string.pack_find_duplicates),getString(R.string.pack_duplicate_scanning),true,false);
			new Thread(()->{
				Level[] matches=null;
				try{matches=manager.findIdenticalPacks(id);}catch(Exception ignored){}
				final Level[] result=matches;
				gd.runOnUiThread(()->{
					if(!gd.ownsLiveUi())return;
					progress.dismiss();
					if(!currentDetail(menu,manager,token))return;
					String message;
					if(result==null)message=getString(R.string.pack_duplicate_failed);
					else if(result.length==0)message=getString(R.string.pack_duplicate_none);
					else{
						StringBuilder text=new StringBuilder(gd.getString(R.string.pack_duplicate_found,result.length));
						for(Level other:result)text.append("\n").append(other.getName()).append(" (#").append(other.getId()).append(")");
						message=text.toString();
					}
					new android.app.AlertDialog.Builder(gd).setTitle(R.string.pack_find_duplicates)
						.setMessage(message).setPositiveButton(android.R.string.ok,null).show();
				});
			},"InstalledMrgDuplicates").start();
		});
	}

	@Override
	public MenuScreen getCurrentMenu() {
		return null;
	}

	@Override
	public void setCurrentMenu(MenuScreen e1, boolean flag) {
	}

	@Override
	public void handleAction(MenuElement item) {
		if (actionOwnerLive()&&elementOwner.menu!=null&&item instanceof ActionMenuElement) {
			final GDActivity gd = elementOwner;
			final Menu menu = elementOwner.menu;
			final LevelsManager manager=gd.levelsManager;
			final Object token=detailToken;
			if(!currentDetail(menu,manager,token)||!menu.levelScreen.menuItems.contains(item))return;

			switch (((ActionMenuElement) item).getActionValue()) {
				case ActionMenuElement.DELETE:
					if (!level.isInstalled())
						break;

					org.happysanta.gd.Helpers.showConfirm(gd,()->currentDetail(menu,manager,token),
							getString(R.string.pack_archive),
							getString(R.string.pack_archive_notice),
							new Runnable() {
								@Override
								public void run() {
									manager.archiveAsync(level, new Runnable() {
										@Override
										public void run() {
											if(!currentDetail(menu,manager,token))return;
											long id = level.getId();

											MenuScreen target = menu.getCurrentMenu().getNavTarget();
											if (target instanceof InstalledLevelsMenuScreen) {
												InstalledLevelsMenuScreen installedScreen = (InstalledLevelsMenuScreen) target;
												LevelMenuElement el = installedScreen.getElementByLevelId(id, 0);
												if (el != null)
													installedScreen.deleteElement(el);
												level.setId(0);
												menu.back();
											} else if (target instanceof DownloadLevelsMenuScreen) {
												DownloadLevelsMenuScreen downloadScreen = (DownloadLevelsMenuScreen) target;
												LevelMenuElement el = downloadScreen.getElementByLevelId(id, 0);
												if (el != null)
													el.setInstalled(false);

												level.setId(0);
												buildScreen();
											}
										}
									});
								}
							},
							null
					);
					break;

				case ActionMenuElement.INSTALL:
					manager.downloadLevel(level, new Callback() {
						@Override
						public void onDone(Object... objects) {
							if(!currentDetail(menu,manager,token))return;
							long id = (long) objects[0];
							level.setId(id);

							MenuScreen target = menu.getCurrentMenu().getNavTarget();
							if (target instanceof DownloadLevelsMenuScreen) {
								DownloadLevelsMenuScreen downloadScreen = (DownloadLevelsMenuScreen) target;
								LevelMenuElement el = downloadScreen.getElementByLevelId(id, 0);
								if (el != null)
									el.setInstalled(true);
							}

							buildScreen();
						}
					});
					break;

				case ActionMenuElement.LOAD:
					manager.load(level);
					// buildScreen();
					break;
			}
		}
	}

	@Override
	public String toString() {
		return level.toString();
	}

}