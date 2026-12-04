package org.happysanta.gd.Menu.Views;

import android.content.Context;
import android.widget.ImageView;


public class MenuImageView extends ImageView {

	public MenuImageView(Context context) {
		super(context);
	}

	@Override
	public void setImageResource(final int resid) {
		MenuUi.dispatch(this,new Runnable() {
			@Override
			public void run() {
				MenuImageView.super.setImageResource(resid);
			}
		});
	}

	@Override
	public void setVisibility(final int visibility) {
		MenuUi.dispatch(this,new Runnable() {
			@Override
			public void run() {
				MenuImageView.super.setVisibility(visibility);
			}
		});
	}

}
