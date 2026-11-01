package net.cactii.mathdoku.ui;

import android.annotation.TargetApi;
import android.app.Activity;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;

/**
 * Keeps the content of an activity clear of the system bars and the action
 * bar. As of Android 15 the window of an app is drawn behind the system bars
 * and the action bar is drawn over the content. On older versions Android
 * reserves this space itself.
 */
final class WindowInsetsPadding {
	private WindowInsetsPadding() {
	}

	/**
	 * Starts adding the padding to the content of the given activity. The
	 * insets given to the content already include the action bar.
	 * 
	 * @param activity
	 *            The activity.
	 */
	static void apply(Activity activity) {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
			applyToContent(activity);
		}
	}

	/**
	 * Updates the padding after the action bar was shown or hidden.
	 * 
	 * @param activity
	 *            The activity.
	 */
	static void update(Activity activity) {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
			activity.findViewById(android.R.id.content).requestApplyInsets();
		}
	}

	@TargetApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
	private static void applyToContent(final Activity activity) {
		activity.findViewById(android.R.id.content).setOnApplyWindowInsetsListener(
				new View.OnApplyWindowInsetsListener() {
					@Override
					public WindowInsets onApplyWindowInsets(View view,
							WindowInsets windowInsets) {
						Insets insets = windowInsets.getInsets(WindowInsets.Type
								.systemBars()
								| WindowInsets.Type.displayCutout());
						view.setPadding(insets.left, insets.top, insets.right,
								insets.bottom);
						return windowInsets;
					}
				});
	}
}
