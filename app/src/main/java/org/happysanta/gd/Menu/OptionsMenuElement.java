package org.happysanta.gd.Menu;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import java.util.Arrays;
import org.happysanta.gd.Global;
import org.happysanta.gd.Menu.Views.MenuImageView;
import org.happysanta.gd.Menu.Views.MenuTextView;
import org.happysanta.gd.R;
// import com.grishka.agdtr.R;

import static org.happysanta.gd.Helpers.getDp;
import static org.happysanta.gd.Helpers.getGDActivity;
import static org.happysanta.gd.Helpers.logDebug;

public class OptionsMenuElement
		extends ClickableMenuElement
		implements MenuElement, MenuHandler {

	protected volatile int selectedIndex;
	protected String options[];
	protected int unlockedCount;
	protected MenuHandler handler;
	protected MenuScreen optionsScreen = null;
	protected MenuScreen screen = null;
	protected boolean isOnOffToggle;
	protected boolean m_oZ = false;
	protected String selectedOption;
	protected ActionMenuElement optionsScreenItems[] = null;
	private String[] builtOptions;
	protected MenuImageView lockImage = null;
	protected MenuTextView optionTextView = null;

	public OptionsMenuElement(String text, int selectedIndex, MenuHandler handler, String options[], boolean isOnOffToggle, MenuScreen screen) {
		this(screen==null?getGDActivity():screen.ownerActivity,text,selectedIndex,handler,options,isOnOffToggle,screen);
	}

	public OptionsMenuElement(org.happysanta.gd.GDActivity owner,String text,int selectedIndex,MenuHandler handler,String[] options,boolean isOnOffToggle,MenuScreen screen){
		super(owner);
		this.text = text;
		this.selectedIndex = selectedIndex;
		this.handler = handler;
		this.options = options;
		if (this.options == null) this.options = new String[]{""};
		unlockedCount = this.options.length - 1;
		this.isOnOffToggle = isOnOffToggle;

		createAllViews();
		setSelectedOption(selectedIndex);

		if (isOnOffToggle) {
			if (selectedIndex == 1) {
				selectedOption = getString(R.string.off);
			} else {
				selectedOption = getString(R.string.on);
			}
		} else {
			this.screen = screen;
			updateSelectedOption();
			// Submenu views are only needed when the player opens the selector.
		}
	}

	@Override
	protected void createAllViews() {
		Context context = elementOwner;

		super.createAllViews();

		textView.setLayoutParams(new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT,
				LinearLayout.LayoutParams.WRAP_CONTENT
		));

		optionTextView = new MenuTextView(context);
		optionTextView.setText(selectedOption);
		optionTextView.setTextColor(getMenuTextView().getTextColors());
		optionTextView.setTextSize(TEXT_SIZE);
		optionTextView.setTypeface(Global.robotoCondensedTypeface);
		optionTextView.setLayoutParams(new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT,
				LinearLayout.LayoutParams.WRAP_CONTENT
		));
		optionTextView.setPadding(
				textView.getPaddingLeft(),
				textView.getPaddingTop(),
				textView.getPaddingRight(),
				textView.getPaddingBottom()
		);

		lockImage = new MenuImageView(context);
		lockImage.setImageResource(ActionMenuElement.locks[0]);
		lockImage.setScaleType(ImageView.ScaleType.CENTER);
		lockImage.setVisibility(View.GONE);

		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT);
		lp.setMargins(0, 0, getDp(ActionMenuElement.LOCK_IMAGE_MARGIN_RIGHT), 0);
		lockImage.setLayoutParams(lp);
		lockImage.setVisibility(View.GONE);

		layout.addView(lockImage);
		layout.addView(optionTextView);
	}

	private String getString(int resource){return elementOwner.getString(resource);}

	private void updateSelectedOption() {
		selectedOption = options[selectedIndex];
		updateViewText();

		if (selectedIndex > unlockedCount && !isOnOffToggle) {
			lockImage.setVisibility(View.VISIBLE);
		} else {
			lockImage.setVisibility(View.GONE);
		}
	}

	public int getUnlockedCount() {
		return unlockedCount;
	}

	public void setUnlockedCount(int k) {
		int previous=unlockedCount;
		unlockedCount=Math.max(-1,Math.min(k,options.length-1));
		if(optionsScreen!=null&&previous!=unlockedCount){
			int first=Math.max(0,Math.min(previous,unlockedCount)+1);
			int last=Math.min(optionsScreenItems.length-1,Math.max(previous,unlockedCount));
			for(int l=first;l<=last;l++){
				boolean locked=l>unlockedCount;
				optionsScreenItems[l].setLock(locked,locked);
			}
		}
		updateSelectedOption();
	}

	public int getOptionCount() {
		return options.length - 1;
	}

	public String[] getOptions() {
		return options;
	}

	public void setOptions(String as[]) {
		setOptions(as, true);
	}

	public void setOptions(String as[], boolean update) {
		// Compare with the actual built labels, not just array identity.
		if(optionsScreen!=null&&!Arrays.equals(builtOptions,as)){
			optionsScreen=null;optionsScreenItems=null;builtOptions=null;
		}
		options = as;
		if (selectedIndex > options.length - 1)
			selectedIndex = options.length - 1;
		if (unlockedCount > options.length - 1)
			unlockedCount = options.length - 1;
		updateSelectedOption();
		if(update&&optionsScreen!=null)update();
	}

	public int getSelectedOption() {
		return selectedIndex;
	}

	public void setSelectedOption(int k) {
		selectedIndex = k;
		if (selectedIndex > options.length - 1)
			selectedIndex = 0;
		if (selectedIndex < 0)
			selectedIndex = options.length - 1;
		updateSelectedOption();
	}

	public void update() {
		if(isOnOffToggle)return;
		if(optionsScreen!=null&&Arrays.equals(builtOptions,options)){
			optionsScreen.setSelected(selectedIndex);
			return;
		}
		builtOptions=options.clone();
		optionsScreen = new MenuScreen(elementOwner,text,screen);
		optionsScreenItems = new ActionMenuElement[options.length];
		for (int k = 0; k < optionsScreenItems.length; k++) {
			if (k > unlockedCount) {
				optionsScreenItems[k] = new ActionMenuElement(elementOwner,options[k],this);
				optionsScreenItems[k].setLock(true, true);
			} else {
				optionsScreenItems[k] = new ActionMenuElement(elementOwner,options[k],this);
			}
			optionsScreen.addItem(optionsScreenItems[k]);
		}
		optionsScreen.setSelected(selectedIndex);

		// System.gc();
	}

	public boolean _charvZ() {
		if (m_oZ) {
			m_oZ = false;
			return true;
		} else {
			return m_oZ;
		}
	}

	@Override
	public void handleAction(MenuElement item) {
		if(!actionOwnerLive()||optionsScreenItems==null)return;
		for(int k=0;k<optionsScreenItems.length;k++){
			if(item!=optionsScreenItems[k])continue;
			selectedIndex=k;
			updateSelectedOption();
			handler.setCurrentMenu(screen,true);
			handler.handleAction(this);
			return;
		}
		// Ignore callbacks from a submenu invalidated by a different pack/group.
	}

	@Override
	public MenuScreen getCurrentMenu() {
		if(!isOnOffToggle)update();
		return optionsScreen;
	}

	@Override
	public void setCurrentMenu(MenuScreen e1, boolean flag) {
	}

	@Override
	protected void updateViewText() {
		if (textView != null && textView instanceof MenuTextView)
			((MenuTextView) textView).setTextOnUiThread(getTextForView());
		if (optionTextView != null) optionTextView.setTextOnUiThread(selectedOption);
	}

	@Override
	public void performAction(int k) {
		if(!actionOwnerLive()||disabled||handler==null)return;
		// logDebug("OptionMenuElement performAction: k = " + k);
		switch (k) {
			case MenuScreen.KEY_FIRE:
				if (isOnOffToggle) {
					selectedIndex++;
					if (selectedIndex > 1)
						selectedIndex = 0;
					if (selectedIndex == 1)
						selectedOption = getString(R.string.off);
					else
						selectedOption = getString(R.string.on);
					updateViewText();
					handler.handleAction(this);
					return;
				} else {
					m_oZ = true;
					handler.handleAction(this);
					return;
				}

			case MenuScreen.KEY_RIGHT:
				if (isOnOffToggle) {
					if (selectedIndex == 1) {
						selectedIndex = 0;
						selectedOption = getString(R.string.on);
						handler.handleAction(this);
						updateViewText();
					}
					return;
				}
				selectedIndex++;
				if (selectedIndex > options.length - 1)
					selectedIndex = options.length - 1;
				else
					handler.handleAction(this);
				updateSelectedOption();
				return;

			case MenuScreen.KEY_LEFT: // '\003'
				if (isOnOffToggle) {
					if (selectedIndex == 0) {
						selectedIndex = 1;
						selectedOption = getString(R.string.off);
						handler.handleAction(this);
						updateViewText();
					}
					return;
				}
				selectedIndex--;
				if (selectedIndex < 0) {
					selectedIndex = 0;
				} else {
					updateSelectedOption();
					handler.handleAction(this);
				}
				updateSelectedOption();
				break;
		}
	}

	public void setScreen(MenuScreen screen) {
		this.screen = screen;
		if(optionsScreen!=null)optionsScreen.setNavTarget(screen);
	}

	@Override
	protected String getTextForView() {
		return text + ": ";
	}

	@Override
	protected void onHighlightChanged() {
		lockImage.setImageResource(ActionMenuElement.locks[isHighlighted ? 2 : 0]);
	}

}
