package art.arcane.laymonitor.proxy.velocity;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.tree.LiteralCommandNode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LayMonitorCommandTreeTest {
  private record Source(boolean permitted) {
  }

  private final List<String> runs = new ArrayList<>();
  private final CommandDispatcher<Source> dispatcher = new CommandDispatcher<>();

  LayMonitorCommandTreeTest() {
    LiteralCommandNode<Source> laymonitor = dispatcher.register(LayMonitorCommandTree.<Source>literal("laymonitor", Source::permitted,
        (Source source, String alias, String[] arguments) -> runs.add(alias + ":" + String.join(",", arguments)),
        (Source source, String alias, String[] arguments) -> List.of("monitor", "network")));
    dispatcher.register(LiteralArgumentBuilder.<Source>literal("re")
        .requires(laymonitor.getRequirement()).redirect(laymonitor).executes(laymonitor.getCommand()));
  }

  @Test
  void unpermittedSourceGetsUnknownCommandSoTheProxyForwardsIt() {
    CommandSyntaxException bare = assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("laymonitor", new Source(false)));
    CommandSyntaxException withArguments = assertThrows(CommandSyntaxException.class,
        () -> dispatcher.execute("laymonitor monitor", new Source(false)));
    assertEquals(CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand(), bare.getType());
    assertEquals(CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand(), withArguments.getType());
    assertTrue(runs.isEmpty());
  }

  @Test
  void permittedSourceRunsWithAliasAndArguments() throws CommandSyntaxException {
    dispatcher.execute("laymonitor", new Source(true));
    dispatcher.execute("laymonitor network  join", new Source(true));
    dispatcher.execute("re monitor", new Source(true));
    assertEquals(List.of("laymonitor:", "laymonitor:network,join", "re:monitor"), runs);
  }

  @Test
  void suggestionsReplaceOnlyTheLastWord() {
    Suggestions suggestions = dispatcher.getCompletionSuggestions(dispatcher.parse("laymonitor network j", new Source(true))).join();
    List<String> texts = new ArrayList<>();
    for (Suggestion suggestion : suggestions.getList()) {
      texts.add(suggestion.getText());
      assertEquals("laymonitor network ".length(), suggestion.getRange().getStart());
    }
    assertEquals(List.of("monitor", "network"), texts);
  }

  @Test
  void splitDropsBlankArguments() {
    assertArrayEquals(new String[0], LayMonitorCommandTree.split("  "));
    assertArrayEquals(new String[]{"a", "b"}, LayMonitorCommandTree.split(" a  b "));
    assertEquals("re", LayMonitorCommandTree.alias("/re monitor"));
  }
}
