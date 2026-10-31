package net.cactii.mathdoku;

import net.cactii.mathdoku.painter.Painter;
import net.cactii.mathdoku.storage.database.DatabaseHelper;
import net.cactii.mathdoku.util.Util;

import org.robolectric.Robolectric;

import android.app.Activity;

/**
 * Sets up the singletons which the grid, the generator and the database code
 * expect to exist. These are normally created by AppFragmentActivity.
 */
public final class TestEnvironment {
	private TestEnvironment() {
	}

	public static void setUp() {
		Activity activity = Robolectric.buildActivity(Activity.class).setup()
				.get();
		Preferences.getInstance(activity);
		DatabaseHelper.getInstance(activity);
		new Util(activity);
		Painter.getInstance();
	}

	/**
	 * Closes the database so that the next test gets a new, empty one.
	 */
	public static void tearDown() {
		DatabaseHelper.getInstance().close();
	}
}
