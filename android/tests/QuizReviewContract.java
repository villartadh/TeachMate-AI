package org.teachmate.offline;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class QuizReviewContract {
    private static int passed;
    private static void check(boolean valid) { if (!valid) throw new AssertionError("Review contract " + passed); passed++; }
    private static void refuses(QuizReview gate, QuizDraft d) {
        try { gate.export(d, false); throw new AssertionError("unreviewed export"); }
        catch (IllegalStateException expected) { passed++; }
    }
    private static QuizDraft complete() {
        QuizDraft d = new QuizDraft();
        d.title = "  Test quiz  ";
        QuizDraft.Item q = d.items.get(0);
        q.question = "  Which is a letter?  ";
        q.choices[0] = " A ";
        q.choices[1] = " B ";
        q.choices[2] = " C ";
        q.choices[3] = " D ";
        q.answer = 1;
        return d;
    }
    public static void main(String[] args) throws Exception {
        if (args.length == 3 && args[0].equals("export")) {
            QuizDraft d = QuizDraft.decode(Files.readAllBytes(Path.of(args[1])));
            QuizReview g = new QuizReview();
            g.approve(d);
            System.out.write(g.export(d, args[2].equals("teacher")));
            return;
        }
        if (args.length == 2 && args[0].equals("validate")) {
            QuizDraft d = QuizDraft.decode(Files.readAllBytes(Path.of(args[1])));
            System.out.print(QuizReview.problem(d) == null ? "valid" : "invalid");
            return;
        }
        QuizReview g = new QuizReview();
        QuizDraft d = complete();
        check(QuizReview.problem(d) == null);
        refuses(g, d);
        g.approve(d);
        check(g.isReviewed() && g.authorized(d));
        String s = new String(g.export(d, false), StandardCharsets.UTF_8);
        String t = new String(g.export(d, true), StandardCharsets.UTF_8);
        check(s.equals("Test quiz\nName: ____________________    Score: ______\n\nChoose the correct answer.\n\n1. Which is a letter?\n   A. A\n   B. B\n   C. C\n   D. D\n"));
        check(t.equals(s + "\nAnswer Key\n1. B"));
        check(!s.contains("Answer Key"));
        d.items.get(0).answer = 2;
        refuses(g,d);
        check(!g.isReviewed());
        d.items.get(0).answer = 1;
        refuses(g,d);
        g.approve(d);
        g.invalidate();
        refuses(g,d);
        g.approve(d);
        QuizDraft restored = QuizDraft.decode(d.encode());
        QuizReview fresh = new QuizReview();
        refuses(fresh,restored);
        check(!g.authorized(restored));
        // Even byte-identical reopened data is a new draft and cannot inherit approval.
        refuses(g,restored);
        g.approve(d);
        d.language = "Filipino";
        refuses(g,d);
        g.approve(d);
        s = new String(g.export(d,false),StandardCharsets.UTF_8);
        t = new String(g.export(d,true),StandardCharsets.UTF_8);
        check(s.contains("Pangalan:") && s.contains("Piliin ang tamang sagot.") && !s.contains("Susi sa Pagwawasto"));
        check(t.equals(s + "\nSusi sa Pagwawasto\n1. B"));
        d.items.get(0).choices[1] = "\uFF21"; // NFKC equivalent of A
        check(QuizReview.problem(d).contains("distinct"));
        refuses(g,d);
        d.items.get(0).choices[1] = "\u00a0\u3000";
        check(QuizReview.problem(d).contains("four choices"));
        d.items.get(0).choices[1] = "B";
        d.items.get(0).answer = -1;
        check(QuizReview.problem(d).contains("correct answer"));
        try { g.approve(d); throw new AssertionError("incomplete approved"); } catch (IllegalArgumentException expected) { passed++; }
        d.items.get(0).answer = 0;
        d.title = "\ufeff\u2028";
        check(QuizReview.problem(d).contains("title"));
        d.title = "Quiz";
        QuizDraft.Item q = new QuizDraft.Item();
        q.question = "WHICH\u3000IS A LETTER?";
        for (int i = 0; i < 4; i++) q.choices[i] = Integer.toString(i);
        q.answer = 0;
        d.items.add(q);
        check(QuizReview.problem(d).contains("duplicates"));
        q.question = "New question";
        check(QuizReview.problem(d) == null);
        g.approve(d);
        d.items.remove(1);
        refuses(g,d);
        System.out.println("PASS " + passed + " independent review and export contracts");
    }
}
