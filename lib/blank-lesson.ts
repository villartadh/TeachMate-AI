import type { LessonPlan } from "../types/lesson-plan";
import type { LessonInput } from "./lesson-library";
import { isLessonPlan } from "./lesson-plan";

export const LESSON_GRADES = ["Grade 4", "Grade 5", "Grade 6"] as const;
export const LESSON_SUBJECTS = ["English", "Filipino", "Mathematics", "Science", "Araling Panlipunan", "GMRC"] as const;
export const LESSON_FORMATS = ["ILAW", "DLL"] as const;
export const LESSON_CONTEXT_LIMIT = 2000;
export const LESSON_SECTION_LIMIT = 8000;
export const LESSON_LIST_LIMIT = 20;
export const LESSON_ITEM_LIMIT = 2000;

export const lessonSections = [
  ["learningCompetency", "Learning Competency", 4],
  ["objectives", "Learning Objectives", 3],
  ["learnerContext", "Learner Context", 5],
  ["materials", "Learning Materials", 2],
  ["preLesson", "Pre-Lesson Activity", 6],
  ["learningExperience", "Learning Experience", 8],
  ["guidedPractice", "Guided Practice", 8],
  ["independentPractice", "Independent Practice", 8],
  ["assessment", "Assessment", 8],
  ["assignment", "Assignment", 6],
  ["remediation", "Remediation", 6],
  ["enrichment", "Enrichment", 6],
] as const;

/** Do not change the permissive schema-1 reader: existing backups stay readable. */
export function createBlankLesson(raw: unknown): LessonInput | null {
  if (!raw || typeof raw !== "object") return null;
  const input = raw as Record<string, unknown>;
  function field(key: string): string {
    const value = input[key];
    return typeof value === "string" && value.length <= LESSON_CONTEXT_LIMIT ? value.trim() : "";
  }
  const gradeLevel = field("gradeLevel"), subject = field("subject");
  const topic = field("topic"), competency = field("competency"), format = field("format");
  if (!LESSON_GRADES.some(v => v === gradeLevel) || !LESSON_SUBJECTS.some(v => v === subject)
      || !LESSON_FORMATS.some(v => v === format) || !topic || !competency) return null;
  return { gradeLevel, subject, topic, format, plan: {
    learningCompetency: competency, objectives: [""], learnerContext: "", materials: [""],
    preLesson: "", learningExperience: "", guidedPractice: "", independentPractice: "",
    assessment: "", assignment: "", remediation: "", enrichment: "",
  }};
}

/** A separate authoring gate, not a persisted schema migration. */
export function validateLessonEdits(value: unknown): string | null {
  if (!isLessonPlan(value)) return "Invalid lesson structure.";
  for (const [key, label] of lessonSections) {
    const section = value[key];
    if (Array.isArray(section)) {
      if (section.length < 1 || section.length > LESSON_LIST_LIMIT ||
          section.some(item => !item.trim() || item.length > LESSON_ITEM_LIMIT))
        return label + ": enter 1–" + LESSON_LIST_LIMIT + " complete items (up to " + LESSON_ITEM_LIMIT + " characters each).";
    } else {
      const limit = key === "learningCompetency" ? LESSON_CONTEXT_LIMIT : LESSON_SECTION_LIMIT;
      if (!section.trim() || section.length > limit) return label + ": enter a complete section (up to " + limit + " characters).";
    }
  }
  return null;
}

export function normalizeLessonEdits(plan: LessonPlan): LessonPlan {
  if (validateLessonEdits(plan)) throw new Error("Incomplete or invalid lesson.");
  return {
    learningCompetency: plan.learningCompetency.trim(), objectives: plan.objectives.map(text => text.trim()),
    learnerContext: plan.learnerContext.trim(), materials: plan.materials.map(text => text.trim()),
    preLesson: plan.preLesson.trim(), learningExperience: plan.learningExperience.trim(),
    guidedPractice: plan.guidedPractice.trim(), independentPractice: plan.independentPractice.trim(),
    assessment: plan.assessment.trim(), assignment: plan.assignment.trim(),
    remediation: plan.remediation.trim(), enrichment: plan.enrichment.trim(),
  };
}
