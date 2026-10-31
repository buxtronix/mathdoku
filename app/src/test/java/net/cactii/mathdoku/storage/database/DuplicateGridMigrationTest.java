package net.cactii.mathdoku.storage.database;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

import net.cactii.mathdoku.TestEnvironment;
import net.cactii.mathdoku.grid.Grid;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

/**
 * The rows in these tests follow what the app really left in the database on a
 * device: an empty statistics row for the hidden grid, and the real progress
 * on a duplicate grid which includes the operators.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class DuplicateGridMigrationTest {
	private static final String HIDDEN = "1:00000101020303040205060407050808:0,4,0:1,5,0:2,1,0:3,2,0:4,4,0:5,7,0:6,3,0:7,1,0:8,2,0";
	private static final String DUPLICATE = "1:00000101020303040205060407050808:0,4,4:1,5,1:2,1,2:3,2,4:4,4,3:5,7,1:6,3,0:7,1,0:8,2,4";
	private static final String OTHER_PUZZLE = "1:00000101020203030405050604070706:0,4,4:1,1,2:2,2,4:3,1,2:4,1,2:5,1,2:6,2,4:7,4,4";
	private static final long SEED = 1414676763693911261L;
	private static final String CREATED = "2026-10-31 17:55:25.204";
	private static final String LATER = "2026-10-31 17:56:27.290";

	private SQLiteDatabase mDb;

	@Before
	public void setUp() {
		TestEnvironment.setUp();
		mDb = DatabaseHelper.getDatabase();
	}

	@After
	public void tearDown() {
		TestEnvironment.tearDown();
	}

	private long grid(String definition, boolean hidden, long seed) {
		ContentValues values = new ContentValues();
		values.put("definition", definition);
		values.put("grid_size", 4);
		values.put("date_created", CREATED);
		values.put("game_seed", seed);
		values.put("generator_revision_number", 604);
		values.put("puzzle_complexity", "VERY_EASY");
		values.put("hide_operators", hidden);
		values.put("max_cage_result", 99);
		values.put("max_cage_size", 2);
		return mDb.insertOrThrow("grid", null, values);
	}

	private long attempt(long gridId, String data, int status) {
		ContentValues values = new ContentValues();
		values.put("grid_id", gridId);
		values.put("date_created", CREATED);
		values.put("date_updated", LATER);
		values.put("revision", 604);
		values.put("data", data);
		values.put("status", status);
		return mDb.insertOrThrow("solving_attempt", null, values);
	}

	private long placeholderStatistics(long gridId) {
		ContentValues values = new ContentValues();
		values.put("grid_id", gridId);
		values.put("first_move", CREATED);
		values.put("last_move", CREATED);
		values.put("cells_empty", 16);
		values.put("include_in_statistics", "true");
		return mDb.insertOrThrow("statistics", null, values);
	}

	private long progressStatistics(long gridId, int replay, long elapsed,
			boolean finished) {
		ContentValues values = new ContentValues();
		values.put("grid_id", gridId);
		values.put("replay", replay);
		values.put("first_move", CREATED);
		values.put("last_move", LATER);
		values.put("elapsed_time", elapsed);
		values.put("cells_filled", 3);
		values.put("finished", finished ? "true" : "false");
		values.put("include_in_statistics", "false");
		return mDb.insertOrThrow("statistics", null, values);
	}

	private void migrate() {
		new DatabaseHelperAccess().upgrade(mDb, 604, 605);
	}

	private static class DatabaseHelperAccess {
		void upgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
			DatabaseHelper.getInstance().onUpgrade(db, oldVersion, newVersion);
		}
	}

	private int count(String table, String where) {
		Cursor cursor = mDb.rawQuery("SELECT COUNT(*) FROM " + table
				+ " WHERE " + where, null);
		try {
			cursor.moveToFirst();
			return cursor.getInt(0);
		} finally {
			cursor.close();
		}
	}

	private String statistics(String column, long id) {
		Cursor cursor = mDb.rawQuery("SELECT " + column
				+ " FROM statistics WHERE _id = " + id, null);
		try {
			assertTrue("no statistics row " + id, cursor.moveToFirst());
			return cursor.getString(0);
		} finally {
			cursor.close();
		}
	}

	private String readFixture() throws IOException {
		StringBuilder data = new StringBuilder();
		BufferedReader reader = new BufferedReader(new InputStreamReader(
				getClass().getResourceAsStream(
						"/fixtures/game-in-progress-r599.txt"), "UTF-8"));
		try {
			String line;
			while ((line = reader.readLine()) != null) {
				data.append(line).append('\n');
			}
		} finally {
			reader.close();
		}
		return data.toString();
	}

	@Test
	public void gameInProgressKeepsItsProgress() throws IOException {
		long hidden = grid(HIDDEN, true, SEED);
		long attempt = attempt(hidden, readFixture(), 50);
		placeholderStatistics(hidden);
		long duplicate = grid(DUPLICATE, false, SEED);
		long progress = progressStatistics(duplicate, -1, 72120, false);

		migrate();

		assertEquals(1, count("grid", "1 = 1"));
		assertEquals(1, count("grid", "_id = " + hidden));
		assertEquals(1, count("statistics", "1 = 1"));
		assertEquals(String.valueOf(hidden), statistics("grid_id", progress));
		assertEquals("72120", statistics("elapsed_time", progress));
		assertEquals("0", statistics("replay", progress));
		assertEquals("true", statistics("include_in_statistics", progress));

		// The game loads with its progress and is not duplicated again.
		Grid grid = new Grid();
		assertTrue(grid.load((int) attempt));
		assertEquals(hidden, grid.getRowId());
		assertEquals(72120, grid.getElapsedTime());
		assertEquals(1, count("grid", "1 = 1"));
		assertEquals(1, count("statistics", "1 = 1"));
	}

	@Test
	public void finishedGameCountsAsFinished() {
		long hidden = grid(HIDDEN, true, SEED);
		attempt(hidden, "data", 100);
		placeholderStatistics(hidden);
		long progress = progressStatistics(grid(DUPLICATE, false, SEED), -1,
				141619, true);

		migrate();

		assertEquals(1, count("statistics",
				"finished = 'true' AND include_in_statistics = 'true'"));
		assertEquals("true", statistics("include_in_statistics", progress));
	}

	@Test
	public void replaysAreRenumberedAndLastFinishedOneCounts() {
		long hidden = grid(HIDDEN, true, SEED);
		attempt(hidden, "first", 100);
		placeholderStatistics(hidden);
		long duplicate = grid(DUPLICATE, false, SEED);
		long second = attempt(duplicate, "second", 100);
		long third = attempt(duplicate, "third", 50);
		long first = progressStatistics(duplicate, -1, 1000, true);
		long replay = progressStatistics(duplicate, 0, 2000, true);
		long unfinished = progressStatistics(duplicate, 1, 3000, false);

		migrate();

		assertEquals(3, count("solving_attempt", "grid_id = " + hidden));
		assertEquals(1, count("solving_attempt", "_id = " + second
				+ " AND grid_id = " + hidden));
		assertEquals(1, count("solving_attempt", "_id = " + third
				+ " AND grid_id = " + hidden));
		assertEquals(3, count("statistics", "grid_id = " + hidden));
		assertEquals("0", statistics("replay", first));
		assertEquals("1", statistics("replay", replay));
		assertEquals("2", statistics("replay", unfinished));
		assertEquals("false", statistics("include_in_statistics", first));
		assertEquals("true", statistics("include_in_statistics", replay));
		assertEquals("false", statistics("include_in_statistics", unfinished));
	}

	@Test
	public void otherGridsAreNotChanged() {
		// A hidden game without a duplicate.
		long hidden = grid(HIDDEN, true, 1L);
		long hiddenProgress = progressStatistics(hidden, 0, 500, true);

		// A game with the same seed which is another puzzle.
		long other = grid(OTHER_PUZZLE, false, 1L);
		long otherProgress = progressStatistics(other, 0, 700, true);

		// The same puzzle with another seed.
		long unrelated = grid(DUPLICATE, false, 2L);
		long unrelatedProgress = progressStatistics(unrelated, 0, 900, true);

		migrate();

		assertEquals(3, count("grid", "1 = 1"));
		assertEquals(String.valueOf(hidden),
				statistics("grid_id", hiddenProgress));
		assertEquals(String.valueOf(other),
				statistics("grid_id", otherProgress));
		assertEquals(String.valueOf(unrelated),
				statistics("grid_id", unrelatedProgress));
	}

	@Test
	public void gridWithoutCountedStatisticsCountsItsLatestFinishedOne() {
		long grid = grid(OTHER_PUZZLE, false, 1L);
		long first = progressStatistics(grid, 0, 1000, true);
		long second = progressStatistics(grid, 1, 2000, true);
		long unfinished = progressStatistics(grid, 2, 3000, false);

		migrate();

		assertEquals("false", statistics("include_in_statistics", first));
		assertEquals("true", statistics("include_in_statistics", second));
		assertEquals("false", statistics("include_in_statistics", unfinished));
	}

	@Test
	public void gridWithCountedStatisticsIsNotChanged() {
		long grid = grid(OTHER_PUZZLE, false, 1L);
		long counted = progressStatistics(grid, 0, 1000, true);
		long other = progressStatistics(grid, 1, 2000, true);
		ContentValues included = new ContentValues();
		included.put("include_in_statistics", "true");
		mDb.update("statistics", included, "_id = " + counted, null);

		migrate();

		assertEquals("true", statistics("include_in_statistics", counted));
		assertEquals("false", statistics("include_in_statistics", other));
	}

	@Test
	public void migrationCanRunTwice() {
		long hidden = grid(HIDDEN, true, SEED);
		placeholderStatistics(hidden);
		long progress = progressStatistics(grid(DUPLICATE, false, SEED), -1,
				5000, false);

		migrate();
		migrate();

		assertEquals(1, count("grid", "1 = 1"));
		assertEquals("5000", statistics("elapsed_time", progress));
	}

	@Test
	public void upgradeFromBefore604StillResetsTheTables() {
		grid(HIDDEN, true, SEED);

		new DatabaseHelperAccess().upgrade(mDb, 599, 605);

		assertEquals(0, count("grid", "1 = 1"));
	}
}
