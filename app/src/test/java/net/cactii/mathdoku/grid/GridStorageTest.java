package net.cactii.mathdoku.grid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

import net.cactii.mathdoku.TestEnvironment;
import net.cactii.mathdoku.storage.database.DatabaseHelper;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class GridStorageTest {
	private static final String DEFINITION = "1:00000101020303040205060407050808:0,4,0:1,5,0:2,1,0:3,2,0:4,4,0:5,7,0:6,3,0:7,1,0:8,2,0";
	private static final String VISIBLE_DEFINITION = "1:00000101020203030405050604070706:0,4,4:1,1,2:2,2,4:3,1,2:4,1,2:5,1,2:6,2,4:7,4,4";
	private static final String TIMESTAMP = "2026-10-31 17:55:25.204";
	private static final int STATUS_UNFINISHED = 50;

	@Before
	public void setUp() {
		TestEnvironment.setUp();
	}

	@After
	public void tearDown() {
		TestEnvironment.tearDown();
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

	/**
	 * Stores a game as MathDoku 2.12 left it in the database.
	 * 
	 * @return The id of the solving attempt.
	 */
	private int insertGameFromRevision599(String data) {
		SQLiteDatabase db = DatabaseHelper.getDatabase();

		ContentValues grid = new ContentValues();
		grid.put("definition", DEFINITION);
		grid.put("grid_size", 4);
		grid.put("date_created", TIMESTAMP);
		grid.put("game_seed", 1414676763693911261L);
		grid.put("generator_revision_number", 599);
		grid.put("puzzle_complexity", "VERY_EASY");
		grid.put("hide_operators", 1);
		grid.put("max_cage_result", 99);
		grid.put("max_cage_size", 2);
		long gridId = db.insertOrThrow("grid", null, grid);

		ContentValues attempt = new ContentValues();
		attempt.put("grid_id", gridId);
		attempt.put("date_created", TIMESTAMP);
		attempt.put("date_updated", TIMESTAMP);
		attempt.put("revision", 599);
		attempt.put("data", data);
		attempt.put("status", STATUS_UNFINISHED);
		long attemptId = db.insertOrThrow("solving_attempt", null, attempt);

		ContentValues statistics = new ContentValues();
		statistics.put("grid_id", gridId);
		statistics.put("first_move", TIMESTAMP);
		statistics.put("last_move", TIMESTAMP);
		db.insertOrThrow("statistics", null, statistics);

		return (int) attemptId;
	}

	@Test
	public void gameSavedByRevision599IsRestored() throws IOException {
		Grid grid = new Grid();
		assertTrue(grid.load(insertGameFromRevision599(readFixture())));

		assertEquals(4, grid.getGridSize());
		assertTrue(grid.isActive());
		assertFalse(grid.isSolutionRevealed());
		assertEquals(9, grid.mCages.size());
		assertEquals(8, grid.countMoves());

		assertEquals(1, grid.getCellAt(0, 0).getUserValue());
		assertEquals(4, grid.getCellAt(0, 0).getCorrectValue());
		assertEquals(3, grid.getCellAt(0, 3).getUserValue());
		assertEquals(grid.getCellAt(0, 3), grid.getSelectedCell());

		GridCell pencilled = grid.getCellAt(1, 1);
		assertEquals(3, pencilled.countPossibles());
		assertTrue(pencilled.hasPossible(1));
		assertTrue(pencilled.hasPossible(3));
		assertTrue(pencilled.hasPossible(4));

		assertTrue(grid.mCages.get(0).isOperatorHidden());
	}

	@Test
	public void undoHistoryFromRevision599Works() throws IOException {
		Grid grid = new Grid();
		assertTrue(grid.load(insertGameFromRevision599(readFixture())));

		assertTrue(grid.undoLastMove());
		assertEquals(0, grid.getCellAt(0, 3).getUserValue());

		assertTrue(grid.undoLastMove());
		GridCell cell = grid.getCellAt(2, 2);
		assertEquals(1, cell.countPossibles());
		assertTrue(cell.hasPossible(2));
		assertEquals(6, grid.countMoves());
	}

	@Test
	public void gameIsSavedInTheSameFormatItWasRead() throws IOException {
		String data = readFixture();
		Grid grid = new Grid();
		assertTrue(grid.load(insertGameFromRevision599(data)));
		assertEquals(data, grid.toStorageString());
	}

	@Test
	public void savedGameRoundTrip() {
		Grid grid = new Grid();
		assertTrue(grid.load(DEFINITION));
		grid.setActive(true);
		assertTrue(grid.insertInDatabase());

		grid.setSelectedCell(grid.getCellAt(1, 1));
		grid.getCellAt(1, 1).addPossible(2);
		grid.getCellAt(2, 2).setUserValue(3);
		assertTrue(grid.save());

		Grid restored = new Grid();
		assertTrue(restored.load(grid.getSolvingAttemptId()));
		assertEquals(grid.toStorageString(), restored.toStorageString());
	}

	@Test
	public void hiddenOperatorGameIsNotDuplicatedWhenLoaded() {
		Grid grid = new Grid();
		assertTrue(grid.load(DEFINITION));
		grid.setActive(true);
		grid.getGridGeneratingParameters().mHideOperators = true;
		assertTrue(grid.insertInDatabase());

		Grid restored = new Grid();
		assertTrue(restored.load(grid.getSolvingAttemptId()));

		assertEquals(grid.getRowId(), restored.getRowId());
		assertEquals(grid.getGridStatistics().mId,
				restored.getGridStatistics().mId);
		assertTrue(restored.getGridGeneratingParameters().mHideOperators);
		assertEquals(DEFINITION, restored.toGridDefinitionString());
	}

	/**
	 * Makes the ids of statistics differ from the ids of solving attempts, as
	 * they do in a database which contains duplicate grids.
	 */
	private void offsetStatisticsIds() {
		ContentValues statistics = new ContentValues();
		statistics.put("grid_id", 9999);
		statistics.put("first_move", TIMESTAMP);
		statistics.put("last_move", TIMESTAMP);
		DatabaseHelper.getDatabase().insertOrThrow("statistics", null,
				statistics);
	}

	private void finish(Grid grid) {
		for (GridCell cell : grid.mCells) {
			cell.setUserValue(cell.getCorrectValue());
		}
		assertTrue(grid.checkIfSolved());
		assertTrue(grid.save());
	}

	private String includedReplays(Grid grid) {
		Cursor cursor = DatabaseHelper.getDatabase().rawQuery(
				"SELECT replay FROM statistics WHERE grid_id = "
						+ grid.getRowId()
						+ " AND include_in_statistics = 'true' ORDER BY replay",
				null);
		try {
			StringBuilder replays = new StringBuilder();
			while (cursor.moveToNext()) {
				replays.append(cursor.getInt(0)).append(' ');
			}
			return replays.toString().trim();
		} finally {
			cursor.close();
		}
	}

	private Grid finishedGame() {
		Grid grid = new Grid();
		assertTrue(grid.load(VISIBLE_DEFINITION));
		grid.setActive(true);
		assertTrue(grid.insertInDatabase());
		finish(grid);
		return grid;
	}

	@Test
	public void finishedReplayCountsWhenIdsMatch() {
		Grid grid = finishedGame();
		grid.replay();
		assertEquals("0", includedReplays(grid));

		finish(grid);

		assertEquals("1", includedReplays(grid));
	}

	@Test
	public void finishedReplayCountsWhenIdsDiffer() {
		offsetStatisticsIds();
		Grid grid = finishedGame();
		grid.replay();

		finish(grid);

		assertEquals("1", includedReplays(grid));
	}

	@Test
	public void unfinishedReplayDoesNotCount() {
		offsetStatisticsIds();
		Grid grid = finishedGame();
		grid.replay();
		grid.getCellAt(0, 0).setUserValue(1);
		assertTrue(grid.save());

		assertEquals("0", includedReplays(grid));
	}

	@Test
	public void corruptSaveIsRejected() {
		assertFalse(new Grid().load(insertGameFromRevision599("GRID:true")));
	}
}
