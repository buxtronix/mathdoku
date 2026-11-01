package net.cactii.mathdoku.util;

import java.io.File;

import androidx.core.content.FileProvider;
import android.content.Context;
import android.net.Uri;

/**
 * The files which can be attached to an email. They are only readable by the
 * app which is chosen to send the email.
 */
public final class SharedFiles {
	public static final String FEEDBACK_LOG_FILE_NAME = "device_info_and_settings.txt";
	public static final String SCREENDUMP_FILE_NAME = "screendump.png";
	public static final String AVOIDABLE_MOVES_CHART_FILE_NAME = "avoidable_moves.png";
	public static final String CHEATS_CHART_FILE_NAME = "cheats.png";

	private SharedFiles() {
	}

	/**
	 * Get the uri which can be used to share a file. An intent using this uri
	 * needs the flag to grant read access.
	 * 
	 * @param context
	 *            The context.
	 * @param filename
	 *            The name of a file in the files directory of the app.
	 * @return The uri of the file.
	 */
	public static Uri getUri(Context context, String filename) {
		return FileProvider.getUriForFile(context, context.getPackageName()
				+ ".fileprovider", new File(context.getFilesDir(), filename));
	}
}
