package net.cactii.mathdoku.storage.database;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

/**
 * Repairs games with hidden operators. Up to revision 604 the hide operators
 * column was always read as false, so each time such a game was loaded its
 * definition included the operators. This did not match the stored grid, and a
 * duplicate grid was inserted. All statistics and replays of the game were
 * stored with that duplicate, while the original grid kept the first solving
 * attempt and an empty statistics record.
 */
class DuplicateGridMigration {
	private DuplicateGridMigration() {
	}

	/**
	 * Merges the duplicate of each grid with hidden operators into that grid.
	 * 
	 * @param db
	 *            The database to be repaired.
	 */
	static void run(SQLiteDatabase db) {
		Cursor cursor = db.query(GridDatabaseAdapter.TABLE, new String[] {
				GridDatabaseAdapter.KEY_ROWID,
				GridDatabaseAdapter.KEY_DEFINITION,
				GridDatabaseAdapter.KEY_GAME_SEED },
				GridDatabaseAdapter.KEY_HIDE_OPERATORS + " = 1", null, null,
				null, null);
		try {
			while (cursor.moveToNext()) {
				int gridId = cursor.getInt(0);
				int duplicateGridId = findDuplicate(db, gridId,
						cursor.getString(1), cursor.getLong(2));
				if (duplicateGridId >= 0) {
					merge(db, duplicateGridId, gridId);
				}
			}
		} finally {
			cursor.close();
		}

		StatisticsDatabaseAdapter.repairIncludedStatistics(db);
	}

	/**
	 * Finds the duplicate of a grid with hidden operators.
	 * 
	 * @return The id of the duplicate grid. -1 in case it does not exist.
	 */
	private static int findDuplicate(SQLiteDatabase db, int gridId,
			String definition, long gameSeed) {
		String puzzle = withoutOperators(definition);
		Cursor cursor = db.query(GridDatabaseAdapter.TABLE, new String[] {
				GridDatabaseAdapter.KEY_ROWID,
				GridDatabaseAdapter.KEY_DEFINITION },
				GridDatabaseAdapter.KEY_GAME_SEED + " = " + gameSeed + " AND "
						+ GridDatabaseAdapter.KEY_HIDE_OPERATORS + " = 0 AND "
						+ GridDatabaseAdapter.KEY_ROWID + " != " + gridId,
				null, null, null, null);
		try {
			while (cursor.moveToNext()) {
				if (puzzle.equals(withoutOperators(cursor.getString(1)))) {
					return cursor.getInt(0);
				}
			}
		} finally {
			cursor.close();
		}
		return -1;
	}

	/**
	 * Removes the operator from each cage in a grid definition.
	 */
	static String withoutOperators(String definition) {
		String[] parts = definition.split(":");
		StringBuilder puzzle = new StringBuilder(parts[0]);
		for (int i = 1; i < parts.length; i++) {
			puzzle.append(':');
			int operator = parts[i].lastIndexOf(',');
			puzzle.append(operator < 0 ? parts[i] : parts[i].substring(0,
					operator));
		}
		return puzzle.toString();
	}

	private static void merge(SQLiteDatabase db, int duplicateGridId,
			int gridId) {
		SolvingAttemptDatabaseAdapter.moveToGrid(db, duplicateGridId, gridId);
		StatisticsDatabaseAdapter.mergeGrid(db, duplicateGridId, gridId);
		db.delete(GridDatabaseAdapter.TABLE, GridDatabaseAdapter.KEY_ROWID
				+ " = " + duplicateGridId, null);
	}
}
