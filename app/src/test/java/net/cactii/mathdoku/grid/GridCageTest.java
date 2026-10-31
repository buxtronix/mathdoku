package net.cactii.mathdoku.grid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import net.cactii.mathdoku.TestEnvironment;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class GridCageTest {
	private Grid mGrid;

	@Before
	public void setUp() {
		TestEnvironment.setUp();
		mGrid = new Grid();
		mGrid.setGridSize(4);

		// Setting a value updates the borders of the neighbouring cells, so
		// cells which are not used by a test need a cage as well.
		GridCage unused = new GridCage(mGrid);
		mGrid.mCages.add(unused);
		for (int i = 0; i < 16; i++) {
			GridCell cell = new GridCell(mGrid, i);
			cell.setCageId(unused.mId);
			mGrid.mCells.add(cell);
		}
	}

	@After
	public void tearDown() {
		TestEnvironment.tearDown();
	}

	private GridCage cage(int result, int action, boolean hideOperator,
			int... cellNumbers) {
		GridCage cage = new GridCage(mGrid);
		cage.mId = mGrid.mCages.size();
		for (int cellNumber : cellNumbers) {
			GridCell cell = mGrid.mCells.get(cellNumber);
			cell.setCageId(cage.mId);
			cage.mCells.add(cell);
		}
		mGrid.mCages.add(cage);
		cage.setCageResults(result, action, hideOperator);
		return cage;
	}

	private static Set<String> possibles(GridCage cage) {
		Set<String> possibles = new HashSet<String>();
		for (int[] possible : cage.getPossibleNums()) {
			possibles.add(Arrays.toString(possible));
		}
		return possibles;
	}

	private static Set<String> setOf(String... values) {
		return new HashSet<String>(Arrays.asList(values));
	}

	private void fill(GridCage cage, int... values) {
		for (int i = 0; i < values.length; i++) {
			cage.mCells.get(i).setUserValue(values[i]);
		}
	}

	@Test
	public void singleCellHasOnlyItsResult() {
		assertEquals(setOf("[3]"),
				possibles(cage(3, GridCage.ACTION_NONE, false, 0)));
	}

	@Test
	public void subtractionPossibles() {
		assertEquals(
				setOf("[1, 2]", "[2, 1]", "[2, 3]", "[3, 2]", "[3, 4]",
						"[4, 3]"),
				possibles(cage(1, GridCage.ACTION_SUBTRACT, false, 0, 1)));
	}

	@Test
	public void divisionPossibles() {
		assertEquals(setOf("[1, 2]", "[2, 1]", "[2, 4]", "[4, 2]"),
				possibles(cage(2, GridCage.ACTION_DIVIDE, false, 0, 1)));
	}

	@Test
	public void additionPossiblesExcludeRepeatsInARow() {
		assertEquals(setOf("[1, 4]", "[4, 1]", "[2, 3]", "[3, 2]"),
				possibles(cage(5, GridCage.ACTION_ADD, false, 0, 1)));
	}

	@Test
	public void multiplicationAllowsARepeatWhenNotInLine() {
		// Cells 1 and 4 share neither a row nor a column, so both may be 2.
		Set<String> possibles = possibles(cage(12, GridCage.ACTION_MULTIPLY,
				false, 0, 1, 4));
		assertEquals(7, possibles.size());
		assertTrue(possibles.contains("[3, 2, 2]"));
		assertFalse(possibles.contains("[2, 2, 3]"));
	}

	@Test
	public void hiddenOperatorCombinesAllOperators() {
		// 1 and 3 by subtraction, 2 and 4 by subtraction or division, and 1
		// and 2 by multiplication or division.
		assertEquals(
				setOf("[1, 3]", "[3, 1]", "[2, 4]", "[4, 2]", "[1, 2]",
						"[2, 1]"),
				possibles(cage(2, GridCage.ACTION_SUBTRACT, true, 0, 1)));
	}

	@Test
	public void hiddenOperatorIsSameWhenActionIsUnknown() {
		// A shared puzzle with hidden operators has no action at all.
		assertEquals(
				setOf("[1, 3]", "[3, 1]", "[2, 4]", "[4, 2]", "[1, 2]",
						"[2, 1]"),
				possibles(cage(2, GridCage.ACTION_NONE, false, 0, 1)));
	}

	@Test
	public void incompleteCageIsNeverWrong() {
		GridCage cage = cage(5, GridCage.ACTION_ADD, false, 0, 1);
		cage.mCells.get(0).setUserValue(1);
		assertTrue(cage.checkCageMathsCorrect(false));
	}

	@Test
	public void completedCageMathsAreChecked() {
		GridCage add = cage(5, GridCage.ACTION_ADD, false, 0, 1);
		fill(add, 1, 4);
		assertTrue(add.checkCageMathsCorrect(false));
		fill(add, 2, 4);
		assertFalse(add.checkCageMathsCorrect(false));

		GridCage subtract = cage(1, GridCage.ACTION_SUBTRACT, false, 4, 5);
		fill(subtract, 2, 3);
		assertTrue(subtract.checkCageMathsCorrect(false));

		GridCage multiply = cage(6, GridCage.ACTION_MULTIPLY, false, 8, 9);
		fill(multiply, 3, 2);
		assertTrue(multiply.checkCageMathsCorrect(false));

		GridCage divide = cage(2, GridCage.ACTION_DIVIDE, false, 12, 13);
		fill(divide, 2, 4);
		assertTrue(divide.checkCageMathsCorrect(false));
		fill(divide, 1, 4);
		assertFalse(divide.checkCageMathsCorrect(false));
	}

	@Test
	public void hiddenOperatorAcceptsAnyMatchingOperator() {
		GridCage cage = cage(2, GridCage.ACTION_SUBTRACT, true, 0, 1);
		fill(cage, 2, 4);
		assertTrue(cage.checkCageMathsCorrect(false));
		fill(cage, 1, 2);
		assertTrue(cage.checkCageMathsCorrect(false));
		fill(cage, 1, 4);
		assertFalse(cage.checkCageMathsCorrect(false));
	}

	@Test
	public void storageStringRoundTrip() {
		GridCage cage = cage(12, GridCage.ACTION_MULTIPLY, true, 0, 1, 4);
		GridCage restored = new GridCage(mGrid);
		assertTrue(restored.fromStorageString(cage.toStorageString(), 599));
		assertEquals(cage.toStorageString(), restored.toStorageString());
	}

	@Test
	public void storageFromBeforeRevision369IsRejected() {
		GridCage cage = cage(5, GridCage.ACTION_ADD, false, 0, 1);
		assertFalse(new GridCage(mGrid).fromStorageString(
				cage.toStorageString(), 368));
	}
}
