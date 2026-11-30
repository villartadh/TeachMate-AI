import {parseAssessmentRequest,type AssessmentRequest} from "./assessment-generation";
import type {Assessment} from "./assessment";
import type {Worksheet} from "./worksheet";
import type {Reviewer} from "./reviewer";

type BlankDraft<T>={draft:T;language:AssessmentRequest["language"]};

// Blank drafts are intentionally incomplete. Only the existing output validators
// can authorize a completed draft for review and export.
export function createBlankAssessment(raw:unknown):BlankDraft<Assessment>|null{
 const input=parseAssessmentRequest(raw);
 if(!input)return null;
 return {language:input.language,draft:{title:input.topic,items:Array.from({length:input.count},()=>({question:"",choices:["","","",""],answer:-1}))}};
}
export function createBlankWorksheet(raw:unknown):BlankDraft<Worksheet>|null{
 const input=parseAssessmentRequest(raw);
 if(!input)return null;
 return {language:input.language,draft:{title:input.topic,instructions:input.language==="Filipino"?"Sagutin ang mga sumusunod na gawain.":"Complete the following activities.",items:Array.from({length:input.count},()=>({activity:"",answer:""}))}};
}
export function createBlankReviewer(raw:unknown):BlankDraft<Reviewer>|null{
 const input=parseAssessmentRequest(raw);
 if(!input)return null;
 return {language:input.language,draft:{title:input.topic,overview:"",items:Array.from({length:input.count},()=>({concept:"",explanation:""}))}};
}
