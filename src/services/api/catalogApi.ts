import { api } from './client';
import type { PageResponse, PatternResponse, QuestionResponse } from './types';

export function getQuestions(size: number) {
  return api.get<PageResponse<QuestionResponse>>(`/api/questions?size=${size}`);
}

export function getPatterns() {
  return api.get<PatternResponse[]>('/api/patterns');
}
