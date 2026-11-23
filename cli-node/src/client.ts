export interface WorkflowResponse {
  id: string;
  jiraTicketId: string;
  platformType: string;
  status: string;
  createdAt: string;
  updatedAt?: string;
  completedAt?: string;
  steps?: WorkflowStep[];
}

export interface WorkflowStep {
  id: string;
  agentType: string;
  status: string;
  confidenceScore?: number;
  duration?: number;
  createdAt: string;
}

export interface StartWorkflowRequest {
  jiraTicketId: string;
  platform: string;
}

/**
 * Simple REST client for the Jira-to-PR backend API.
 */
export class RestClient {
  private baseUrl: string;

  constructor(baseUrl: string) {
    this.baseUrl = baseUrl.endsWith('/') ? baseUrl.slice(0, -1) : baseUrl;
  }

  private async request(
    path: string,
    method: 'GET' | 'POST' = 'GET',
    body?: unknown
  ): Promise<string> {
    const url = `${this.baseUrl}${path}`;
    const options: RequestInit = {
      method,
      headers: {
        Accept: 'application/json',
      },
      signal: AbortSignal.timeout(30_000),
    };

    if (body !== undefined) {
      options.headers = { ...options.headers, 'Content-Type': 'application/json' };
      options.body = JSON.stringify(body);
    }

    const response = await fetch(url, options);

    if (!response.ok) {
      const errorText = await response.text();
      throw new Error(`HTTP ${response.status}: ${response.statusText} - ${errorText}`);
    }

    return response.text();
  }

  async get(path: string): Promise<string> {
    return this.request(path, 'GET');
  }

  async post(path: string, body?: unknown): Promise<string> {
    return this.request(path, 'POST', body);
  }

  async getJson<T>(path: string): Promise<T> {
    const text = await this.get(path);
    return JSON.parse(text) as T;
  }

  async postJson<T>(path: string, body?: unknown): Promise<T> {
    const text = await this.post(path, body);
    return JSON.parse(text) as T;
  }

  async getHtml(path: string): Promise<string> {
    return this.get(path);
  }
}
