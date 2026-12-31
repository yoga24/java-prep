import { keyOf, parseTopic, type Question, type QuizItem, type Topic } from './parse.ts';
import planFile from '../../content/java/plan.json';

const lessons = import.meta.glob<string>('../../content/java/*/topic.md', { query: '?raw', import: 'default', eager: true });
const questionFiles = import.meta.glob<string>('../../content/java/*/questions.md', { query: '?raw', import: 'default', eager: true });
const quizzes = import.meta.glob<QuizItem[]>('../../content/java/*/quiz.json', { import: 'default', eager: true });

export const topics: Topic[] = Object.keys(lessons).sort().map(path => {
  const dir = path.slice(0, path.lastIndexOf('/'));
  return parseTopic(dir.slice(dir.lastIndexOf('/') + 1), lessons[path], questionFiles[`${dir}/questions.md`], quizzes[`${dir}/quiz.json`]);
});
export const topicBySlug = new Map(topics.map(t => [t.slug, t]));
export const questions: Question[] = topics.flatMap(t => t.questions);
export const questionByKey = new Map(questions.map(q => [keyOf(q), q]));

/** `link` opens the matching page. `done` names the topic whose completion also ticks the item. */
export interface PlanItem { id: string; text: string; link: string; done?: string }
export interface PlanDay { day: string; label: string; added?: boolean; items: PlanItem[] }
export const plan = planFile as PlanDay[];
