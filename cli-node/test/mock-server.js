// Simple mock HTTP server for testing the CLI
// Run with: node test/mock-server.js
import http from 'http';

const PORT = 18080;
const workflows = new Map();

function generateId() {
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    return (c === 'x' ? r : (r & 0x3) | 0x4).toString(16);
  });
}

function createWorkflow(jiraTicketId, platform) {
  const id = generateId();
  const now = new Date().toISOString();
  const workflow = {
    id,
    jiraTicketId,
    platformType: platform,
    status: 'RESEARCH',
    createdAt: now,
    updatedAt: now,
    completedAt: null,
    steps: [
      {
        id: generateId(),
        agentType: 'RESEARCHER',
        status: 'IN_PROGRESS',
        confidenceScore: undefined,
        duration: 1200,
        createdAt: now,
      },
    ],
  };
  workflows.set(id, workflow);
  return workflow;
}

function respond(res, statusCode, body) {
  const data = JSON.stringify(body);
  res.writeHead(statusCode, {
    'Content-Type': 'application/json',
    'Content-Length': Buffer.byteLength(data),
  });
  res.end(data);
}

const server = http.createServer((req, res) => {
  const url = new URL(req.url, `http://localhost:${PORT}`);
  const path = url.pathname;
  const method = req.method;

  console.log(`[${new Date().toISOString()}] ${method} ${path}`);

  // GET /api/workflows - list all workflows
  if (method === 'GET' && path === '/api/workflows') {
    const list = Array.from(workflows.values());
    return respond(res, 200, list);
  }

  // POST /api/workflows - create a new workflow
  if (method === 'POST' && path === '/api/workflows') {
    let body = '';
    req.on('data', (chunk) => (body += chunk));
    req.on('end', () => {
      try {
        const { jiraTicketId, platform } = JSON.parse(body);
        const workflow = createWorkflow(jiraTicketId || 'TEST-1', platform || 'GITHUB');
        return respond(res, 201, workflow);
      } catch (e) {
        return respond(res, 400, { error: 'Invalid JSON body' });
      }
    });
    return;
  }

  // GET /api/workflows/:id - get workflow by ID
  if (method === 'GET' && path.match(/^\/api\/workflows\/[^/]+$/)) {
    const id = path.split('/').pop();
    const workflow = workflows.get(id);
    if (!workflow) {
      return respond(res, 404, { error: 'Workflow not found' });
    }
    return respond(res, 200, workflow);
  }

  // GET /api/workflows/:id/plan - get plan HTML
  if (method === 'GET' && path.match(/^\/api\/workflows\/[^/]+\/plan$/)) {
    const id = path.split('/').pop().replace('/plan', '');
    const parts = path.split('/');
    const workflowId = parts[parts.length - 2];
    const workflow = workflows.get(workflowId);
    if (!workflow) {
      return respond(res, 404, { error: 'Workflow not found' });
    }
    const html = `<!DOCTYPE html><html><head><title>Plan for ${workflow.jiraTicketId}</title></head><body><h1>Implementation Plan</h1><p>Ticket: ${workflow.jiraTicketId}</p><p>Status: ${workflow.status}</p></body></html>`;
    res.writeHead(200, { 'Content-Type': 'text/html' });
    res.end(html);
    return;
  }

  // POST /api/workflows/:id/approve - approve workflow
  if (method === 'POST' && path.match(/^\/api\/workflows\/[^/]+\/approve$/)) {
    const parts = path.split('/');
    const id = parts[parts.length - 2];
    const workflow = workflows.get(id);
    if (!workflow) {
      return respond(res, 404, { error: 'Workflow not found' });
    }
    workflow.status = 'EXECUTE';
    workflow.updatedAt = new Date().toISOString();
    workflow.steps.push({
      id: generateId(),
      agentType: 'EXECUTOR',
      status: 'IN_PROGRESS',
      confidenceScore: undefined,
      duration: 0,
      createdAt: workflow.updatedAt,
    });
    return respond(res, 200, workflow);
  }

  // POST /api/workflows/:id/cancel - cancel workflow
  if (method === 'POST' && path.match(/^\/api\/workflows\/[^/]+\/cancel$/)) {
    const parts = path.split('/');
    const id = parts[parts.length - 2];
    const workflow = workflows.get(id);
    if (!workflow) {
      return respond(res, 404, { error: 'Workflow not found' });
    }
    workflow.status = 'CANCELLED';
    workflow.updatedAt = new Date().toISOString();
    workflow.completedAt = workflow.updatedAt;
    return respond(res, 200, workflow);
  }

  // 404 for unknown routes
  respond(res, 404, { error: 'Not found' });
});

server.listen(PORT, () => {
  console.log(`Mock server running on http://localhost:${PORT}`);
  console.log('Press Ctrl+C to stop');
});
