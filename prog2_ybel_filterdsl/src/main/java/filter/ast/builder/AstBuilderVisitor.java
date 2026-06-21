package filter.ast.builder;

import filter.FilterBaseVisitor;
import filter.FilterParser;
import filter.ast.nodes.CompOp;
import filter.ast.nodes.Expr;
import filter.ast.nodes.Value;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;

public class AstBuilderVisitor extends FilterBaseVisitor<Void> {

  private final Deque<Expr> expressions = new ArrayDeque<>();
  private final Deque<Value> values = new ArrayDeque<>();

  // Public entry point
  public Expr translate(FilterParser.QueryContext ctx) {
    expressions.clear();
    values.clear();

    visit(ctx);
    return expressions.pop();
  }

  // query  : expr EOF
  @Override
  public Void visitQuery(FilterParser.QueryContext ctx) {
    visit(ctx.expr());
    return null;
  }

  // expr: orExpr
  @Override
  public Void visitExpr(FilterParser.ExprContext ctx) {
    visit(ctx.orExpr());
    return null;
  }

  // orExpr : andExpr (OR andExpr)*
  @Override
  public Void visitOrExpr(FilterParser.OrExprContext ctx) {
    visit(ctx.andExpr(0));

    for (var part : ctx.andExpr().subList(1, ctx.andExpr().size())) {
      visit(part);
      var right = expressions.pop();
      var left = expressions.pop();
      expressions.push(new Expr.Or(left, right));
    }

    return null;
  }

  // andExpr: notExpr (AND notExpr)*
  @Override
  public Void visitAndExpr(FilterParser.AndExprContext ctx) {
    visit(ctx.notExpr(0));

    for (var part : ctx.notExpr().subList(1, ctx.notExpr().size())) {
      visit(part);
      var right = expressions.pop();
      var left = expressions.pop();
      expressions.push(new Expr.And(left, right));
    }

    return null;
  }

  // notExpr: NOT notExpr | primary
  @Override
  public Void visitNotExpr(FilterParser.NotExprContext ctx) {
    if (ctx.NOT() != null) {
      visit(ctx.notExpr());
      expressions.push(new Expr.Not(expressions.pop()));
    } else {
      visit(ctx.primary());
    }

    return null;
  }

  // primary: comparison | '(' expr ')'
  @Override
  public Void visitPrimary(FilterParser.PrimaryContext ctx) {
    if (ctx.comparison() != null) {
      visit(ctx.comparison());
    } else {
      visit(ctx.expr());
    }

    return null;
  }

  // comparison
  //   : IDENTIFIER op=COMPOP value=literal
  //   | IDENTIFIER IN '(' literalList ')'
  @Override
  public Void visitComparison(FilterParser.ComparisonContext ctx) {
    var field = ctx.IDENTIFIER().getText();

    if (ctx.op != null) {
      visit(ctx.value);
      expressions.push(
          new Expr.Comparison(field, CompOp.fromSymbol(ctx.op.getText()), values.pop()));
    } else {
      visit(ctx.literalList());

      var literalValues = new ArrayList<Value>();
      for (int i = 0; i < ctx.literalList().literal().size(); i++) {
        literalValues.addFirst(values.pop());
      }

      expressions.push(new Expr.InList(field, literalValues));
    }

    return null;
  }

  // literalList: literal (',' literal)*
  @Override
  public Void visitLiteralList(FilterParser.LiteralListContext ctx) {
    for (var literal : ctx.literal()) {
      visit(literal);
    }

    return null;
  }

  // literal: STRING | NUMBER
  @Override
  public Void visitLiteral(FilterParser.LiteralContext ctx) {
    if (ctx.STRING() != null) {
      values.push(new Value.Str(unquote(ctx.STRING().getText())));
    } else {
      values.push(new Value.Num(Integer.parseInt(ctx.NUMBER().getText())));
    }

    return null;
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
