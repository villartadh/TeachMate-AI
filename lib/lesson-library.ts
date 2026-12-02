import type { LessonPlan } from "../types/lesson-plan";
import { isLessonPlan } from "./lesson-plan";

export interface SavedLesson {
  id: string;
  gradeLevel: string;
  subject: string;
  topic: string;
  format: string;
  plan: LessonPlan;
  createdAt: string;
  updatedAt: string;
}
export type LessonInput = Pick<SavedLesson, "gradeLevel" | "subject" | "topic" | "format" | "plan">;
type StorageAdapter = Pick<Storage, "getItem" | "setItem">;
export interface BackupPreview {
  total: number;
  additions: number;
  existing: number;
}
export class UnsupportedBackupVersionError extends Error {
  constructor() { super("Unsupported backup schema version."); }
}
const KEY = "teachmate.lessons.v1";
function validInput(v: unknown): v is LessonInput {
  if (!v || typeof v !== "object") return false;
  const r = v as Record<string, unknown>;
  return ["gradeLevel","subject","topic","format"].every(k => typeof r[k] === "string" && (r[k] as string).trim().length > 0) && isLessonPlan(r.plan);
}
function validRecord(v: unknown): v is SavedLesson {
  if (!validInput(v)) return false;
  const r = v as unknown as Record<string, unknown>;
  return typeof r.id === "string" && r.id.length > 0 && ["createdAt","updatedAt"].every(k => typeof r[k] === "string" && Number.isFinite(Date.parse(r[k] as string)));
}
export function createLessonLibrary(storage: StorageAdapter, id = () => crypto.randomUUID(), now = () => new Date().toISOString()) {
  function list(): SavedLesson[] {
    const raw = storage.getItem(KEY);
    if (raw === null) return [];
    const data: unknown = JSON.parse(raw);
    if (!Array.isArray(data) || !data.every(validRecord) || new Set(data.map(r => r.id)).size !== data.length) throw new Error("Saved lesson data is invalid; existing data was preserved.");
    return data;
  }
  function write(records: SavedLesson[]) { storage.setItem(KEY, JSON.stringify(records)); }
  function save(input: LessonInput, existingId?: string): SavedLesson {
    if (!validInput(input)) throw new Error("Invalid lesson.");
    const records = list();
    const previous = existingId === undefined ? undefined : records.find(r => r.id === existingId);
    if (existingId !== undefined && !previous) throw new Error("Lesson not found.");
    const timestamp = now();
    const record: SavedLesson = {gradeLevel:input.gradeLevel,subject:input.subject,topic:input.topic,format:input.format,plan:structuredClone(input.plan),id:previous?.id ?? id(),createdAt:previous?.createdAt ?? timestamp,updatedAt:timestamp};
    if (!validRecord(record) || (!previous && records.some(r => r.id === record.id))) throw new Error("Invalid or duplicate lesson identity.");
    write(previous ? records.map(r => r.id === record.id ? record : r) : [...records,record]);
    return record;
  }
  function exportBackup(): string {
    return JSON.stringify({schemaVersion:1,lessons:list()},null,2);
  }
  function readBackup(raw:string): SavedLesson[] {
    if(raw.length>10_000_000) throw new Error("Backup exceeds size limit.");
    const data: unknown = JSON.parse(raw);
    if(!data || typeof data!=="object") throw new Error("Invalid backup.");
    const backup=data as Record<string,unknown>;
    if(backup.schemaVersion!==1) {
      if(typeof backup.schemaVersion==="number" && Number.isSafeInteger(backup.schemaVersion) && backup.schemaVersion>1)
        throw new UnsupportedBackupVersionError();
      throw new Error("Invalid backup.");
    }
    if(!Array.isArray(backup.lessons) || !backup.lessons.every(validRecord)) throw new Error("Invalid backup.");
    const incoming=backup.lessons as SavedLesson[];
    if(new Set(incoming.map(r=>r.id)).size!==incoming.length) throw new Error("Duplicate backup identity.");
    return incoming;
  }
  // Native Android exports use deterministic UUIDv3 content IDs. Match exact
  // lesson input as well, because an older Windows original may have a random ID.
  // Ordinary desktop backup IDs retain their prior identity-only behavior.
  function contentKey(r: SavedLesson): string {
    const plan = Object.entries(r.plan).sort(([a],[b])=>a<b?-1:a>b?1:0);
    return JSON.stringify([r.gradeLevel,r.subject,r.topic,r.format,plan]);
  }
  function planImport(raw:string) {
    const incoming=readBackup(raw);
    const existing=list();
    const ids=new Set(existing.map(r=>r.id));
    const content=new Set(existing.map(contentKey));
    const additions: SavedLesson[]=[];
    for(const r of incoming){
      if(ids.has(r.id)) continue;
      const key=contentKey(r);
      const nativeId=/^[0-9a-f]{8}-[0-9a-f]{4}-3[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(r.id);
      if(nativeId && content.has(key)) continue;
      additions.push(r);
      content.add(key);
    }
    return {existing,additions,total:incoming.length};
  }
  function previewBackup(raw:string): BackupPreview {
    const {additions,total}=planImport(raw);
    return {total,additions:additions.length,existing:total-additions.length};
  }
  function importBackup(raw:string): number {
    // Re-read current records at confirmation; the preview is not a write or stale snapshot.
    const {existing,additions}=planImport(raw);
    if(additions.length) write([...existing,...additions]);
    return additions.length;
  }
  return {list,save,exportBackup,previewBackup,importBackup,remove(lessonId:string) {const records=list();if(!records.some(r=>r.id===lessonId)) throw new Error("Lesson not found.");write(records.filter(r=>r.id!==lessonId));},duplicate(lessonId:string) {const record=list().find(r=>r.id===lessonId);if(!record) throw new Error("Lesson not found.");return save(record);},search(query:string, filters:Partial<Pick<SavedLesson,"gradeLevel"|"subject"|"format">>={}) {const q=query.trim().toLowerCase();return list().filter(r=>r.topic.toLowerCase().includes(q)&&(!filters.gradeLevel||r.gradeLevel===filters.gradeLevel)&&(!filters.subject||r.subject===filters.subject)&&(!filters.format||r.format===filters.format));}};
}
