package vazkii.patchouli.fabric.clienttest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;

import vazkii.patchouli.client.book.BookContents;
import vazkii.patchouli.client.book.BookEntry;
import vazkii.patchouli.client.book.ClientBookRegistry;
import vazkii.patchouli.client.book.gui.GuiBook;
import vazkii.patchouli.common.book.BookRegistry;

import java.util.List;

/**
 * PORT-26.4: opens every entry and spread of the test book in a real client, so that broken mixins and crashes
 * in the book's rendering fail the build. Screenshots are for people to look at.
 */
public class PatchouliClientTest implements FabricClientGameTest {
	private static final Identifier BOOK = Identifier.fromNamespaceAndPath("patchouli", "comprehensive_test_book");

	@Override
	public void runTest(ClientGameTestContext ctx) {
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			ctx.waitTicks(20);

			ctx.runOnClient(mc -> {
				BookContents contents = BookRegistry.INSTANCE.books.get(BOOK).getContents();
				if (contents.isErrored()) {
					throw new AssertionError("the test book did not load", contents.getException());
				}
			});
			open(ctx, null, 0);
			ctx.takeScreenshot("book_landing");

			List<BookEntry> entries = ctx.computeOnClient(mc -> List.copyOf(BookRegistry.INSTANCE.books.get(BOOK).getContents().entries.values()));
			if (entries.isEmpty()) {
				throw new AssertionError("the test book has no entries");
			}
			for (BookEntry entry : entries) {
				int pages = ctx.computeOnClient(mc -> entry.getPages().size());
				for (int page = 0; page < Math.max(1, pages); page += 2) {
					open(ctx, entry.getId(), page);
					ctx.takeScreenshot("entry_" + entry.getId().getPath().replace('/', '_') + "_" + page);
				}
			}
			ctx.setScreen(() -> null);

			server.runCommand("item replace entity @a hotbar.0 with patchouli:guide_book[patchouli:book=\"" + BOOK + "\"]");
			server.runCommand("item replace entity @a hotbar.1 with minecraft:grass_block");
			ctx.waitTicks(10);
			ctx.takeScreenshot("hud");
			quickLookup(ctx);
			ctx.setScreen(() -> null);
			ctx.waitTicks(5);
		}
	}

	private static void open(ClientGameTestContext ctx, Identifier entry, int page) {
		ctx.runOnClient(mc -> ClientBookRegistry.INSTANCE.displayBookGui(BOOK, entry, page));
		ctx.waitTicks(4);
		assertBookOpen(ctx, entry + " page " + page);
	}

	/** Holding Ctrl over an item in the inventory opens the book at that item's entry. */
	private static void quickLookup(ClientGameTestContext ctx) {
		ctx.setScreen(() -> new InventoryScreen(ctx.computeOnClient(mc -> mc.player)));
		ctx.waitTicks(5);
		// second hotbar slot of the 176x166 inventory
		double[] pos = ctx.computeOnClient(mc -> {
			double scale = mc.getWindow().getGuiScale();
			double left = (mc.getWindow().getGuiScaledWidth() - 176) / 2.0;
			double top = (mc.getWindow().getGuiScaledHeight() - 166) / 2.0;
			return new double[] { (left + 34) * scale, (top + 150) * scale };
		});
		ctx.getInput().setCursorPos(pos[0], pos[1]);
		ctx.waitTicks(3);
		ctx.takeScreenshot("quick_lookup");
		ctx.getInput().holdControl();
		ctx.waitTicks(60);
		ctx.getInput().releaseControl();
		assertBookOpen(ctx, "quick lookup");
		ctx.takeScreenshot("quick_lookup_opened");
	}

	private static void assertBookOpen(ClientGameTestContext ctx, String what) {
		String screen = ctx.computeOnClient(mc -> mc.gui.screen() instanceof GuiBook ? null : String.valueOf(mc.gui.screen()));
		if (screen != null) {
			throw new AssertionError(what + ": no book on screen, but " + screen);
		}
	}
}
