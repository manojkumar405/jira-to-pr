#!/usr/bin/env node
// End-to-end test script for the jira-to-pr CLI
// Run with: node test/cli-test.js
// Starts a mock server, runs all CLI commands, and reports results.

import { spawn } from 'child_process';
import { createServer } from 'http';
import { readFileSync, unlinkSync, existsSync } from 'fs';
import { join, dirname } from 'path';
import { fileURLToPath } from 'url';

const __dirname = dirname(fileURLToPath(import.meta.url));
const CLI = join(__dirname, '..', 'dist', 'index.js');
const MOCK_PORT = 19080;
const MOCK_URL = `http://localhost:${MOCK_PORT}`;
const workflows = new Map();
let testsPassed = 0;
let testsFailed = 0;
const failures = [];

// --- Mock Server ---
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

function respond(res, statusCode, body, contentType = 'application/json') {
  const data = contentType === 'application/json' ? JSON.stringify(body) : body;
  res.writeHead(statusCode, {
    'Content-Type': contentType,
    'Content-Length': Buffer.byteLength(data),
  });
  res.end(data);
}

const mockServer = createServer((req, res) => {
  const url = new URL(req.url, MOCK_URL);
  const path = url.pathname;
  const method = req.method;

  // GET /api/workflows
  if (method === 'GET' && path === '/api/workflows') {
    return respond(res, 200, Array.from(workflows.values()));
  }

  // POST /api/workflows
  if (method === 'POST' && path === '/api/workflows') {
    let body = '';
    req.on('data', (chunk) => (body += chunk));
    req.on('end', () => {
      try {
        const { jiraTicketId, platform } = JSON.parse(body);
        const workflow = createWorkflow(jiraTicketId || 'TEST-1', platform || 'GITHUB');
        return respond(res, 201, workflow);
      } catch {
        return respond(res, 400, { error: 'Invalid JSON body' });
      }
    });
    return;
  }

  // GET /api/workflows/:id
  const getMatch = path.match(/^\/api\/workflows\/([^/]+)$/);
  if (method === 'GET' && getMatch) {
    const workflow = workflows.get(getMatch[1]);
    if (!workflow) return respond(res, 404, { error: 'Workflow not found' });
    return respond(res, 200, workflow);
  }

  // GET /api/workflows/:id/plan
  const planMatch = path.match(/^\/api\/workflows\/([^/]+)\/plan$/);
  if (method === 'GET' && planMatch) {
    const workflow = workflows.get(planMatch[1]);
    if (!workflow) return respond(res, 404, { error: 'Workflow not found' });
    const html = `<!DOCTYPE html><html><head><title>Plan for ${workflow.jiraTicketId}</title></head><body><h1>Implementation Plan</h1><p>Ticket: ${workflow.jiraTicketId}</p><p>Status: ${workflow.status}</p></body></html>`;
    return respond(res, 200, html, 'text/html');
  }

  // POST /api/workflows/:id/approve
  const approveMatch = path.match(/^\/api\/workflows\/([^/]+)\/approve$/);
  if (method === 'POST' && approveMatch) {
    const workflow = workflows.get(approveMatch[1]);
    if (!workflow) return respond(res, 404, { error: 'Workflow not found' });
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

  // POST /api/workflows/:id/cancel
  const cancelMatch = path.match(/^\/api\/workflows\/([^/]+)\/cancel$/);
  if (method === 'POST' && cancelMatch) {
    const workflow = workflows.get(cancelMatch[1]);
    if (!workflow) return respond(res, 404, { error: 'Workflow not found' });
    workflow.status = 'CANCELLED';
    workflow.updatedAt = new Date().toISOString();
    workflow.completedAt = workflow.updatedAt;
    return respond(res, 200, workflow);
  }

  respond(res, 404, { error: 'Not found' });
});

// --- Test Helpers ---
function runCli(args) {
  return new Promise((resolve) => {
    const child = spawn('node', [CLI, '--server', MOCK_URL, ...args], {
      cwd: join(__dirname, '..'),
    });
    let stdout = '';
    let stderr = '';
    child.stdout.on('data', (d) => (stdout += d.toString()));
    child.stderr.on('data', (d) => (stderr += d.toString()));
    child.on('close', (code) => resolve({ code, stdout, stderr }));
  });
}

function assert(condition, message) {
  if (condition) {
    testsPassed++;
    console.log(`  ✓ ${message}`);
  } else {
    testsFailed++;
    failures.push(message);
    console.log(`  ✗ ${message}`);
  }
}

// --- Tests ---
async function runTests() {
  console.log('Starting mock server on port', MOCK_PORT);
  await new Promise((resolve) => mockServer.listen(MOCK_PORT, resolve));

  try {
    // Test 1: Help command
    console.log('\n📋 Test: --help');
    {
      const { code, stdout, stderr } = await runCli(['--help']);
      const output = stdout + stderr;
      assert(code === 0, 'Help exits with code 0');
      assert(output.includes('start'), 'Help lists start command');
      assert(output.includes('status'), 'Help lists status command');
      assert(output.includes('list'), 'Help lists list command');
      assert(output.includes('plan'), 'Help lists plan command');
      assert(output.includes('approve'), 'Help lists approve command');
      assert(output.includes('cancel'), 'Help lists cancel command');
      assert(output.includes('watch'), 'Help lists watch command');
    }

    // Test 2: Start workflow
    console.log('\n🚀 Test: start');
    let workflowId;
    {
      const { code, stdout } = await runCli(['start', '--ticket', 'PROJ-123', '--platform', 'GITHUB']);
      assert(code === 0, 'Start exits with code 0');
      assert(stdout.includes('Workflow ID'), 'Output contains Workflow ID');
      assert(stdout.includes('PROJ-123'), 'Output contains ticket ID');
      workflowId = stdout.match(/([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})/)?.[1];
      assert(workflowId, 'Workflow ID is a valid UUID');
      assert(workflows.has(workflowId), 'Workflow exists in mock server');
    }

    // Test 3: List workflows
    console.log('\n📋 Test: list');
    {
      const { code, stdout } = await runCli(['list']);
      assert(code === 0, 'List exits with code 0');
      assert(stdout.includes('PROJ-123'), 'List shows ticket PROJ-123');
      assert(stdout.includes('RESEARCH'), 'List shows RESEARCH status');
    }

    // Test 4: List raw JSON
    console.log('\n📋 Test: list --raw');
    {
      const { code, stdout } = await runCli(['list', '--raw']);
      assert(code === 0, 'List --raw exits with code 0');
      const parsed = JSON.parse(stdout.trim());
      assert(Array.isArray(parsed), 'Raw output is a JSON array');
      assert(parsed.length >= 1, 'Raw output has at least 1 workflow');
    }

    // Test 5: Status
    console.log('\n📊 Test: status');
    {
      const { code, stdout } = await runCli(['status', '--id', workflowId]);
      assert(code === 0, 'Status exits with code 0');
      assert(stdout.includes('PROJ-123'), 'Status shows ticket ID');
      assert(stdout.includes('RESEARCH'), 'Status shows RESEARCH');
      assert(stdout.includes('RESEARCHER'), 'Status shows RESEARCHER step');
    }

    // Test 6: Plan
    console.log('\n📄 Test: plan');
    const planFile = join(__dirname, 'test_plan_output.html');
    {
      const { code, stdout } = await runCli(['plan', '--id', workflowId, '--output', planFile]);
      assert(code === 0, 'Plan exits with code 0');
      assert(stdout.includes('saved') || stdout.includes('Saved'), 'Plan confirms file saved');
      assert(existsSync(planFile), 'Plan HTML file exists');
      const content = readFileSync(planFile, 'utf-8');
      assert(content.includes('PROJ-123'), 'Plan HTML contains ticket ID');
      assert(content.includes('Implementation Plan'), 'Plan HTML contains title');
    }

    // Test 7: Approve
    console.log('\n✅ Test: approve');
    {
      const { code, stdout } = await runCli(['approve', '--id', workflowId]);
      assert(code === 0, 'Approve exits with code 0');
      assert(stdout.includes('approved') || stdout.includes('Approved'), 'Approve confirms success');
      const wf = workflows.get(workflowId);
      assert(wf.status === 'EXECUTE', 'Workflow status changed to EXECUTE');
    }

    // Test 8: Status after approve
    console.log('\n📊 Test: status after approve');
    {
      const { code, stdout } = await runCli(['status', '--id', workflowId]);
      assert(code === 0, 'Status exits with code 0');
      assert(stdout.includes('EXECUTE'), 'Status shows EXECUTE after approve');
      assert(stdout.includes('EXECUTOR'), 'Status shows EXECUTOR step');
    }

    // Test 9: Cancel
    console.log('\n❌ Test: cancel');
    {
      const { code, stdout } = await runCli(['cancel', '--id', workflowId]);
      assert(code === 0, 'Cancel exits with code 0');
      assert(stdout.includes('cancelled') || stdout.includes('Cancelled'), 'Cancel confirms success');
      const wf = workflows.get(workflowId);
      assert(wf.status === 'CANCELLED', 'Workflow status is CANCELLED');
    }

    // Test 10: Error handling - 404
    console.log('\n⚠️  Test: error handling (404)');
    {
      const { code, stderr } = await runCli(['status', '--id', 'non-existent-id']);
      assert(code !== 0, 'Non-existent workflow exits with error');
      assert(stderr.includes('not found') || stderr.includes('404'), 'Error message mentions not found');
    }

    // Test 11: Error handling - missing required option
    console.log('\n⚠️  Test: error handling (missing option)');
    {
      const { code } = await runCli(['start']);
      assert(code !== 0, 'Missing ticket option exits with error');
    }

    // Test 12: Watch (with timeout)
    console.log('\n👀 Test: watch (timeout after 4s)');
    {
      const watchResult = await new Promise((resolve) => {
        const child = spawn('node', [CLI, '--server', MOCK_URL, 'watch', '--id', workflowId, '--delay', '1'], {
          cwd: join(__dirname, '..'),
        });
        let stdout = '';
        let stderr = '';
        child.stdout.on('data', (d) => (stdout += d.toString()));
        child.stderr.on('data', (d) => (stderr += d.toString()));
        const timer = setTimeout(() => {
          child.kill('SIGTERM');
        }, 4000);
        child.on('close', (c) => {
          clearTimeout(timer);
          resolve({ code: c, stdout, stderr });
        });
      });
      const watchOutput = watchResult.stdout + watchResult.stderr;
      assert(watchOutput.includes('CANCELLED') || watchOutput.includes('cancelled') || watchOutput.includes('Cancelling'), 'Watch shows cancelled or cancelling status');
    }

  } finally {
    // Cleanup
    if (existsSync(join(__dirname, 'test_plan_output.html'))) {
      unlinkSync(join(__dirname, 'test_plan_output.html'));
    }
    mockServer.close();
  }

  // Summary
  console.log('\n' + '='.repeat(50));
  console.log(`Tests passed: ${testsPassed}`);
  console.log(`Tests failed: ${testsFailed}`);
  if (failures.length > 0) {
    console.log('\nFailures:');
    failures.forEach((f) => console.log(`  - ${f}`));
  }
  console.log('='.repeat(50));
  process.exit(testsFailed > 0 ? 1 : 0);
}

runTests().catch((err) => {
  console.error('Test runner error:', err);
  mockServer.close();
  process.exit(1);
});
