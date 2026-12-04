package org.happysanta.gd.Menu;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.View;
import android.widget.RelativeLayout;
import android.widget.Toast;
import org.happysanta.gd.API.*;
import org.happysanta.gd.GDActivity;
import org.happysanta.gd.Menu.Views.MenuImageView;
import org.happysanta.gd.R;
import org.happysanta.gd.API.Response;
import org.happysanta.gd.Settings;
import android.os.Handler;
import android.os.Looper;

import static org.happysanta.gd.Helpers.*;
import static org.happysanta.gd.Helpers.getDp;

public class DownloadLevelsMenuScreen extends LevelsMenuScreen {

	protected final static int API_LIMIT = 100;
	public static API.LevelsSortType sort;

	protected MenuImageView sortImage;
	// protected API api;
	protected Request request;
	protected int offset = 0;
	protected boolean isLoading = false;
	protected boolean fullLoaded = false;
	private final Handler main=new Handler(Looper.getMainLooper());
	private Runnable networkRetry;
	private long requestGeneration;
	protected Toast toast;

	public DownloadLevelsMenuScreen(String title, MenuScreen navTarget) {
		super(title, navTarget);

		// api = new API();
		// api.setSort(sort);

		Context context = listActivity;

		// Sort icon
		sortImage = new MenuImageView(context);
		sortImage.setImageResource(R.drawable.ic_sort);
		sortImage.setAdjustViewBounds(true);
		sortImage.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showSortDialog();
			}
		});
		sortImage.setVisibility(View.GONE);
		sortImage.setPadding(getDp(10), 0, 0, 0);

		RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(
				RelativeLayout.LayoutParams.WRAP_CONTENT,
				getDp(40)
		);
		params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);

		sortImage.setLayoutParams(params);
	}

	@Override
	protected void loadLevels(){
		if(isLoading||fullLoaded||!isLiveList())return;
		if(!checkNetwork())return;
		cancelNetworkRetry();
		final long generation=++requestGeneration;
		final int pageOffset=offset;
		showLoading();
		isLoading=true;
		try{
			request=API.getLevels(pageOffset,API_LIMIT,sort,new ResponseHandler(){
				@Override public void onResponse(Response response){
					if(!current(generation))return;
					request=null;
					LevelsResponse page=new LevelsResponse(response);
					org.happysanta.gd.Storage.Level[] rows=page.getLevels();
					if(rows==null||page.getTotalCount()<0||(rows.length==0&&pageOffset<page.getTotalCount())){
						failPage(getString(R.string.download_error));return;
					}
					if(status!=Statuses.NORMAL){clearList();setStatus(Statuses.NORMAL);}
					hideLoading();
					addElements=new AsyncAddElements(){
						@Override protected void onRendered(boolean success){
							if(!current(generation))return;
							if(!success){offset=0;fullLoaded=false;isLoading=false;return;}
							// Advance only after the actual rows have been published.
							offset=pageOffset+rows.length;
							fullLoaded=rows.length==0||offset>=page.getTotalCount();
							isLoading=false;
							if(!fullLoaded)showLoading();
						}
					};
					addElements.execute(rows);
				}
				@Override public void onError(APIException error){
					if(!current(generation))return;
					request=null;
					failPage(error.getMessage());
				}
			});
		}catch(Exception e){
			// API.getLevels declares a checked exception as well as runtime failures.
			request=null;
			if(current(generation))failPage(getString(R.string.download_error));
		}
	}
	private boolean current(long generation){
		return generation==requestGeneration&&isLiveList();
	}
	private void failPage(String error){
		offset=0;fullLoaded=false;isLoading=false;
		showError(error);
	}
	private void cancelNetworkRetry(){
		if(networkRetry!=null){main.removeCallbacks(networkRetry);networkRetry=null;}
	}
	private void invalidateRequests(){
		requestGeneration++;
		if(request!=null){request.cancel();request=null;}
		cancelNetworkRetry();
		offset=0;isLoading=false;fullLoaded=false;
	}
	@Override public void reloadLevels(){
		if(!isLiveList())return;
		invalidateRequests();
		super.reloadLevels();
	}

	protected void showSortDialog() {
		if(!isLiveList()||listActivity.menu.getCurrentMenu()!=this)return;
		final CharSequence[] items = getStringArray(R.array.sort_variants);

		AlertDialog dialog = new AlertDialog.Builder(listActivity)
				.setTitle(getString(R.string.sort_by))
				.setSingleChoiceItems(items, API.getIdBySortType(sort), new DialogInterface.OnClickListener() {
					public void onClick(DialogInterface dialog, int item) {
						if(!isLiveList()||listActivity.menu.getCurrentMenu()!=DownloadLevelsMenuScreen.this){dialog.dismiss();return;}
						API.LevelsSortType newSort = API.getSortTypeById(item);

						if (newSort != sort) {
							sort = newSort;
							// api.setSort(newSort);
							Settings.setLevelsSort(sort);
							reloadLevels();
						}

						dialog.dismiss();
					}
				})
				.create();

		dialog.show();
	}

	protected boolean checkNetwork(){
		if(isOnline(listActivity))return true;
		if(elements.isEmpty()||status==Statuses.ERROR){
			showError(getString(R.string.waiting_for_network));
			if(networkRetry==null){
				final long generation=requestGeneration;
				networkRetry=new Runnable(){
					@Override public void run(){
						if(networkRetry!=this||!current(generation))return;
						if(isOnline(listActivity)){networkRetry=null;reloadLevels();}
						else main.postDelayed(this,1000L);
					}
				};
				main.postDelayed(networkRetry,1000L);
			}
		}else{
			if(toast!=null)toast.cancel();
			toast=Toast.makeText(listActivity.getApplicationContext(),getString(R.string.no_internet_connection),Toast.LENGTH_SHORT);
			toast.show();
		}
		return false;
	}

	@Override public void onHide(MenuScreen newMenu){
		super.onHide(newMenu);
		Menu owner=listActivity.menu;
		if(newMenu==null||owner==null||newMenu!=owner.levelScreen||newMenu.getNavTarget()!=this){
			invalidateRequests();
			if(toast!=null){toast.cancel();toast=null;}
		}
		listActivity.titleLayout.removeView(sortImage);
		sortImage.setVisibility(View.GONE);
	}

	@Override
	public void onShow() {
		super.onShow();

		GDActivity activity = listActivity;

		activity.titleLayout.addView(sortImage);
		sortImage.setVisibility(View.VISIBLE);
	}

	@Override
	public void onScroll(double percent) {
		if (percent >= 97 && !isLoading && !fullLoaded) {
			loadLevels();
		}
	}

	// Removing a locally displayed row cannot rewind the remote server offset.
	@Override
	public void deleteElement(LevelMenuElement el) {
		super.deleteElement(el);
	}

}
