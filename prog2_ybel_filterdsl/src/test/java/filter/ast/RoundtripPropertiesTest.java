package filter.ast;

import static org.junit.jupiter.api.Assertions.assertEquals;

import filter.ast.builder.AstBuilderPattern;
import filter.ast.builder.AstBuilderVisitor;
import filter.ast.builder.AstBuilders;
import filter.ast.eval.Evaluator;
import filter.ast.nodes.Expr;
import filter.ast.printer.AstPrinter;
import filter.model.Genre;
import filter.model.MediaItem;
import java.util.List;
import net.jqwik.api.*;

public class RoundtripPropertiesTest {
  private static final List<MediaItem> SAMPLE_ITEMS =
      List.of(
          new MediaItem("Yesterday", "Beatles", Genre.ROCK, 1965),
          new MediaItem("Paranoid Android", "Radiohead", Genre.ROCK, 1997),
          new MediaItem("One More Time", "Daft Punk", Genre.ELECTRONIC, 2000));

  @Property
  void patternBuilderRoundtripKeepsAst(@ForAll("simpleQueries") String query) {
    var first = pattern(query);
    var second = pattern(AstPrinter.toString(first));

    assertEquals(first, second);
  }

  @Property
  void visitorBuilderRoundtripKeepsAst(@ForAll("simpleQueries") String query) {
    var first = visitor(query);
    var second = visitor(AstPrinter.toString(first));

    assertEquals(first, second);
  }

  @Property
  void visitorAndPatternBuilderCreateEqualAsts(@ForAll("simpleQueries") String query) {
    assertEquals(pattern(query), visitor(query));
  }

  @Property
  void andWithSameExpressionMatchesLikeOriginalExpression(@ForAll("simpleQueries") String query) {
    var expr = pattern(query);
    var duplicated = new Expr.And(expr, expr);

    for (var item : SAMPLE_ITEMS) {
      assertEquals(Evaluator.matches(item, expr), Evaluator.matches(item, duplicated));
    }
  }

  // ---------- @Provide-Methods for Arbitraries ----------

  @Provide
  Arbitrary<String> fields() {
    return Arbitraries.of("title", "artist", "genre", "year");
  }

  @Provide
  Arbitrary<String> stringLiterals() {
    return Arbitraries.strings()
        .withChars("abcxyz")
        .ofMinLength(1)
        .ofMaxLength(5)
        .map(s -> "\"" + s + "\"");
  }

  @Provide
  Arbitrary<String> numberLiterals() {
    return Arbitraries.integers().between(1900, 2025).map(Object::toString);
  }

  @Provide
  Arbitrary<String> comparisons() {
    Arbitrary<String> ops = Arbitraries.of("==", "!=", "<", "<=", ">", ">=");

    Arbitrary<String> stringComp =
        Combinators.combine(fields(), ops, stringLiterals())
            .as((f, op, lit) -> f + " " + op + " " + lit);

    Arbitrary<String> numberComp =
        Combinators.combine(Arbitraries.of("year"), ops, numberLiterals())
            .as((f, op, lit) -> f + " " + op + " " + lit);

    return Arbitraries.oneOf(stringComp, numberComp);
  }

  @Provide
  Arbitrary<String> simpleQueries() {
    var single = comparisons();
    var doubleQuery =
        Combinators.combine(comparisons(), connectors(), comparisons())
            .as((left, connector, right) -> left + connector + right);
    var tripleQuery =
        Combinators.combine(comparisons(), connectors(), comparisons(), connectors(), comparisons())
            .as(
                (left, firstConnector, middle, secondConnector, right) ->
                    left + firstConnector + middle + secondConnector + right);

    return Arbitraries.oneOf(single, doubleQuery, tripleQuery);
  }

  private static Expr pattern(String query) {
    return AstBuilders.fromQuery(query, new AstBuilderPattern()::translate);
  }

  private static Expr visitor(String query) {
    return AstBuilders.fromQuery(query, new AstBuilderVisitor()::translate);
  }

  private static Arbitrary<String> connectors() {
    return Arbitraries.of(" and ", " or ");
  }
}
