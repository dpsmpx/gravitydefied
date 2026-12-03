package org.happysanta.gd.Menu;

import android.os.AsyncTask;
import org.happysanta.gd.GDActivity;
import org.happysanta.gd.R;
import org.happysanta.gd.Storage.Level;
import org.happysanta.gd.Storage.LevelsManager;

import static org.happysanta.gd.Helpers.getGDActivity;
import static org.happysanta.gd.Helpers.getGameMenu;
import static org.happysanta.gd.Helpers.getString;

public class InstalledLevelsMenuScreen extends LevelsMenuScreen {
	private final LevelsManager levelsManager;
	private boolean isLoading;
	private AsyncLoadLevels asyncLoadLevels;

	public InstalledLevelsMenuScreen(String title, MenuScreen navTarget){
		super(title,navTarget);
		levelsManager=getGDActivity().levelsManager;
	}

	@Override public void loadLevels(){
		if(isLoading||!isLiveList())return;
		showLoading();
		isLoading=true;
		asyncLoadLevels=new AsyncLoadLevels();
		asyncLoadLevels.execute();
	}
	private void cancelRead(){
		AsyncLoadLevels old=asyncLoadLevels;
		asyncLoadLevels=null;
		if(old!=null)old.cancel(true);
		isLoading=false;
	}
	@Override public void onHide(MenuScreen newMenu){
		if(newMenu==null||listActivity.menu==null||newMenu!=listActivity.menu.levelScreen||newMenu.getNavTarget()!=this)cancelRead();
		super.onHide(newMenu);
	}
	@Override protected boolean hideDate(){return true;}
	@Override public void reloadLevels(){
		cancelRead();
		super.reloadLevels();
	}
	private class AsyncLoadLevels extends AsyncTask<Void,Void,Level[]>{
		private final GDActivity activity=getGDActivity();
		@Override protected Level[] doInBackground(Void... params){
			try{return levelsManager.getAllInstalledLevels();}
			catch(RuntimeException e){return null;}
		}
		@Override protected void onPostExecute(Level[] rows){
			if(asyncLoadLevels!=this||isCancelled()||!isLiveList()||activity.levelsManager!=levelsManager)return;
			asyncLoadLevels=null;
			hideLoading();
			if(rows==null){isLoading=false;showError(getString(R.string.error));return;}
			if(status!=Statuses.NORMAL){clearList();setStatus(Statuses.NORMAL);}
			addElements=new AsyncAddElements(){
				@Override protected void onRendered(boolean success){
					isLoading=false;
					if(success&&selectedIndex>=0&&getGameMenu().getCurrentMenu()==getThis())
						listLayout.post(()->{
							if(activity.alive&&!activity.isFinishing()&&!activity.isDestroyed()&&getGameMenu().getCurrentMenu()==getThis()&&selectedIndex>=0&&selectedIndex<elements.size())
								scrollToItem(selectedIndex);
						});
				}
			};
			addElements.execute(rows);
		}
	}
}
