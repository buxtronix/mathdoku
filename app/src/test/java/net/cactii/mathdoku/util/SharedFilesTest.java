package net.cactii.mathdoku.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import android.content.Context;
import android.net.Uri;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SharedFilesTest {
	@Test
	public void filesAreSharedThroughTheProvider() {
		Context context = RuntimeEnvironment.getApplication();

		Uri uri = SharedFiles.getUri(context,
				SharedFiles.FEEDBACK_LOG_FILE_NAME);

		assertEquals("content", uri.getScheme());
		assertEquals(context.getPackageName() + ".fileprovider",
				uri.getAuthority());
		assertEquals(SharedFiles.FEEDBACK_LOG_FILE_NAME,
				uri.getLastPathSegment());
	}
}
