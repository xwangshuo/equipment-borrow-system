import { defHttp } from '/@/utils/http/axios';

enum Api {
  ask = '/eqai/eqAi/ask',
}

export interface AiItem {
  title: string;
  desc: string;
  tag: string;
  tone: string;
}

export interface AiAnswer {
  intent: string;
  answer: string;
  items: AiItem[];
  suggestions: string[];
}

export const askAi = (question: string) =>
  defHttp.post<AiAnswer>({
    url: Api.ask,
    params: { question },
  });
