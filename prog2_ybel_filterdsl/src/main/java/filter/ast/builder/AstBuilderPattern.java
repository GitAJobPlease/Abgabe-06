package filter.ast.builder;

import filter.FilterParser;
import filter.ast.nodes.CompOp;
import filter.ast.nodes.Expr;
import filter.ast.nodes.Value;
import java.util.List;

public class AstBuilderPattern {

  // Public entry point
  // query  : expr EOF
  public Expr translate(FilterParser.QueryContext ctx) {
    return buildExpr(ctx.expr());
  }

  // expr: orExpr
  private Expr buildExpr(FilterParser.ExprContext ctx) {
    return buildOrExpr(ctx.orExpr());
  }

  // orExpr : andExpr (OR andExpr)*
  private Expr buildOrExpr(FilterParser.OrExprContext ctx) {
    var parts = ctx.andExpr();
    var result = buildAndExpr(parts.getFirst());

    for (var part : parts.subList(1, parts.size())) {
      result = new Expr.Or(result, buildAndExpr(part));
    }

    return result;
  }

  // andExpr: notExpr (AND notExpr)*
  private Expr buildAndExpr(FilterParser.AndExprContext ctx) {
    var parts = ctx.notExpr();
    var result = buildNotExpr(parts.getFirst());

    for (var part : parts.subList(1, parts.size())) {
      result = new Expr.And(result, buildNotExpr(part));
    }

    return result;
  }

  // notExpr: NOT notExpr | primary
  private Expr buildNotExpr(FilterParser.NotExprContext ctx) {
    if (ctx.NOT() != null) {
      return new Expr.Not(buildNotExpr(ctx.notExpr()));
    }

    return buildPrimary(ctx.primary());
  }

  // primary: comparison | '(' expr ')'
  private Expr buildPrimary(FilterParser.PrimaryContext ctx) {
    if (ctx.comparison() != null) {
      return buildComparison(ctx.comparison());
    }

    return buildExpr(ctx.expr());
  }

  // comparison
  //   : IDENTIFIER op=COMPOP value=literal
  //   | IDENTIFIER IN '(' literalList ')'
  private Expr buildComparison(FilterParser.ComparisonContext ctx) {
    var field = ctx.IDENTIFIER().getText();

    if (ctx.op != null) {
      return new Expr.Comparison(
          field, CompOp.fromSymbol(ctx.op.getText()), buildLiteral(ctx.value));
    }

    return new Expr.InList(field, buildLiteralList(ctx.literalList()));
  }

  // literalList: literal (',' literal)*
  private List<Value> buildLiteralList(FilterParser.LiteralListContext ctx) {
    return ctx.literal().stream().map(this::buildLiteral).toList();
  }

  // literal: STRING | NUMBER
  private Value buildLiteral(FilterParser.LiteralContext ctx) {
    if (ctx.STRING() != null) {
      return new Value.Str(unquote(ctx.STRING().getText()));
    }

    return new Value.Num(Integer.parseInt(ctx.NUMBER().getText()));
  }

  private static String unquote(String text) {
    var result = new StringBuilder();

    for (int i = 1; i < text.length() - 1; i++) {
      var c = text.charAt(i);
      if (c == '\\' && i + 1 < text.length() - 1) {
        result.append(text.charAt(++i));
      } else {
        result.append(c);
      }
    }

    return result.toString();
  }
}
