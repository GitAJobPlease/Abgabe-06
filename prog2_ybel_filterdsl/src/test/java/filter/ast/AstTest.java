package filter.ast;

import static org.junit.jupiter.api.Assertions.assertEquals;

import filter.ast.builder.AstBuilderPattern;
import filter.ast.builder.AstBuilderVisitor;
import filter.ast.builder.AstBuilders;
import filter.ast.nodes.CompOp;
import filter.ast.nodes.Expr;
import filter.ast.nodes.Value;
import java.util.List;
import org.junit.jupiter.api.Test;

public class AstTest {
  @Test
  void patternBuilderBuildsSimpleComparison() {
    assertEquals(comparison("artist", CompOp.EQ, str("Beatles")), pattern("artist == \"Beatles\""));
  }

  @Test
  void patternBuilderRespectsOperatorPrecedence() {
    var expected =
        new Expr.Or(
            new Expr.InList("genre", List.of(str("rock"), str("jazz"))),
            new Expr.And(
                comparison("year", CompOp.LE, num(1990)),
                new Expr.Not(comparison("artist", CompOp.EQ, str("Beatles")))));

    assertEquals(
        expected,
        pattern("genre in (\"rock\", \"jazz\") or year <= 1990 and not artist == \"Beatles\""));
  }

  @Test
  void patternBuilderKeepsParenthesizedExpressionsNested() {
    var expected =
        new Expr.And(
            new Expr.Or(
                comparison("year", CompOp.LE, num(1990)),
                comparison("artist", CompOp.EQ, str("Beatles"))),
            comparison("year", CompOp.GT, num(1960)));

    assertEquals(expected, pattern("(year <= 1990 or artist == \"Beatles\") and year > 1960"));
  }

  @Test
  void visitorBuilderBuildsLeftAssociativeOrChains() {
    var expected =
        new Expr.Or(
            new Expr.Or(
                comparison("artist", CompOp.EQ, str("Beatles")),
                comparison("artist", CompOp.EQ, str("Queen"))),
            comparison("year", CompOp.GE, num(1990)));

    assertEquals(expected, visitor("artist == \"Beatles\" or artist == \"Queen\" or year >= 1990"));
  }

  @Test
  void visitorAndPatternBuilderCreateEqualTrees() {
    var query = "title != \"Yesterday\" and (genre in (\"rock\", \"jazz\") or year < 1970)";

    assertEquals(pattern(query), visitor(query));
  }

  @Test
  void simplifyRemovesDoubleNotRecursively() {
    var abba = comparison("artist", CompOp.NE, str("ABBA"));
    var expr = new Expr.And(new Expr.Not(new Expr.Not(abba)), new Expr.Not(new Expr.Not(abba)));

    assertEquals(new Expr.And(abba, abba), AstBuilders.simplify(expr));
  }

  private static Expr pattern(String query) {
    return AstBuilders.fromQuery(query, new AstBuilderPattern()::translate);
  }

  private static Expr visitor(String query) {
    return AstBuilders.fromQuery(query, new AstBuilderVisitor()::translate);
  }

  private static Expr.Comparison comparison(String field, CompOp op, Value value) {
    return new Expr.Comparison(field, op, value);
  }

  private static Value.Str str(String text) {
    return new Value.Str(text);
  }

  private static Value.Num num(int value) {
    return new Value.Num(value);
  }
}
