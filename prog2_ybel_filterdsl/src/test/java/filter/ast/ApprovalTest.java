package filter.ast;

import static org.junit.jupiter.api.Assertions.assertEquals;

import filter.FilterParser;
import filter.ast.builder.AstBuilderPattern;
import filter.ast.builder.AstBuilderVisitor;
import filter.ast.builder.AstBuilders;
import filter.ast.nodes.Expr;
import filter.ast.printer.AstPrinter;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.approvaltests.Approvals;
import org.junit.jupiter.api.Test;

public class ApprovalTest {
  private static final List<String> QUERIES =
      List.of(
          "artist == \"Beatles\"",
          "year == 1965",
          "artist == \"Beatles\" and year == 1965",
          "artist == \"Beatles\" or artist == \"Queen\" or year >= 1990",
          "genre in (\"rock\", \"jazz\", \"metal\")",
          "genre in (\"rock\", \"jazz\") or year <= 1990 and not artist == \"Beatles\"",
          "(year <= 1990 or artist == \"Beatles\") and year > 1960",
          "not not artist != \"ABBA\"");

  @Test
  void patternBuilderCreatesApprovedAst() {
    Approvals.verify(render(new AstBuilderPattern()::translate));
  }

  @Test
  void visitorBuilderCreatesApprovedAst() {
    Approvals.verify(render(new AstBuilderVisitor()::translate));
  }

  @Test
  void visitorAndPatternBuilderCreateSameAst() {
    for (var query : QUERIES) {
      assertEquals(prettyPattern(query), prettyVisitor(query), query);
    }
  }

  private static String render(Function<FilterParser.QueryContext, Expr> translator) {
    return QUERIES.stream()
        .map(query -> query + "\n=> " + pretty(query, translator))
        .collect(Collectors.joining("\n\n"));
  }

  private static String prettyPattern(String query) {
    return pretty(query, new AstBuilderPattern()::translate);
  }

  private static String prettyVisitor(String query) {
    return pretty(query, new AstBuilderVisitor()::translate);
  }

  private static String pretty(String query, Function<FilterParser.QueryContext, Expr> translator) {
    return AstPrinter.toString(AstBuilders.fromQuery(query, translator));
  }
}
