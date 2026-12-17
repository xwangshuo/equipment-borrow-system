import { defHttp } from '/@/utils/http/axios';

enum Api {
  ask = '/eqai/eqAi/ask',
  tools = '/eqai/eqAi/tools',
  eval = '/eqai/eqAi/eval',
  policy = '/eqai/eqAi/policy',
}

export interface AiItem {
  title: string;
  desc: string;
  tag: string;
  tone: string;
}

/** 本轮命中的工具轨迹（智能助手 2.0） */
export interface AiToolTrace {
  name: string;
  label: string;
  description?: string;
  readOnly?: boolean;
  elapsedMs?: number;
}

export interface AiAnswer {
  intent: string;
  answer: string;
  items: AiItem[];
  suggestions: string[];
  tool?: AiToolTrace;
}

/** 工具注册表条目 */
export interface AiToolDef {
  name: string;
  label: string;
  description: string;
  intent: string;
  samples: string[];
  readOnly: boolean;
}

export interface AiToolsResp {
  total: number;
  tools: AiToolDef[];
}

/** 内置评测单条用例 */
export interface AiEvalCase {
  question: string;
  expectedIntent: string;
  actualIntent: string;
  pass: boolean;
  ms: number;
}

export interface AiEvalResp {
  total: number;
  passed: number;
  accuracy: number;
  avgMs: number;
  generatedAt: string;
  cases: AiEvalCase[];
}

export const askAi = (question: string) =>
  defHttp.post<AiAnswer>({
    url: Api.ask,
    params: { question },
  });

/** 制度问答（自带 API Key）请求：apiKey 仅随本次请求发送，后端不落库不记日志 */
export interface AiPolicyReq {
  question: string;
  apiKey?: string;
  baseUrl?: string;
  model?: string;
  history?: { role: 'user' | 'assistant'; content: string }[];
}

export interface AiPolicyResp {
  answer: string;
  model?: string;
  elapsedMs?: number;
  source?: string;
}

/** 制度问答直连（OpenAI 兼容接口，默认 DeepSeek） */
export const askAiPolicy = (params: AiPolicyReq) =>
  defHttp.post<AiPolicyResp>({ url: Api.policy, params }, { errorMessageMode: 'none' });

/** 工具注册表（只读工具清单 + 示例问法） */
export const getAiTools = () => defHttp.get<AiToolsResp>({ url: Api.tools }, { errorMessageMode: 'none' });

/** 内置评测集结果（真实调用 ask 逐条比对意图） */
export const getAiEval = () => defHttp.get<AiEvalResp>({ url: Api.eval }, { errorMessageMode: 'none' });