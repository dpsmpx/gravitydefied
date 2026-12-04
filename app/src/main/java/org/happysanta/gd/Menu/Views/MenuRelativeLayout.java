package org.happysanta.gd.Menu.Views;

import android.content.Context;
import android.view.View;
import android.widget.RelativeLayout;


public class MenuRelativeLayout extends RelativeLayout {

	public MenuRelativeLayout(Context context) {
		super(context);
	}

	@Override
	public void removeAllViews() {
		MenuUi.dispatch(this,new Runnable() {
			@Override
			public void run() {
				MenuRelativeLayout.super.removeAllViews();
			}
		});
	}

	@Override
	public void setVisibility(final int visibility) {
		MenuUi.dispatch(this,new Runnable() {
			@Override
			public void run() {
				MenuRelativeLayout.super.setVisibility(visibility);
			}
		});
	}

	@Override
	public void addView(final View view) {
		MenuUi.dispatch(this,new Runnable() {
			@Override
			public void run() {
				MenuRelativeLayout.super.addView(view);
			}
		});
	}

	@Override
	public void setPadding(final int left, final int top, final int right, final int bottom) {
		MenuUi.dispatch(this,new Runnable() {
			@Override
			public void run() {
				MenuRelativeLayout.super.setPadding(left, top, right, bottom);
			}
		});
	}

}
