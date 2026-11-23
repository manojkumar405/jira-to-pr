#!/usr/bin/env node

import { Command } from 'commander';
import { startCommand } from './commands/start.js';
import { statusCommand } from './commands/status.js';
import { listCommand } from './commands/list.js';
import { planCommand } from './commands/plan.js';
import { approveCommand } from './commands/approve.js';
import { cancelCommand } from './commands/cancel.js';
import { watchCommand } from './commands/watch.js';
import { detectCommand } from './commands/detect.js';
import { onboardCommand } from './commands/onboard.js';
import { initCommand } from './commands/init.js';
import { markdownCommand } from './commands/markdown.js';

const program = new Command();

program
  .name('jira-to-pr')
  .description(`Jira-to-PR Agent Orchestration Framework

Customize any project by writing Markdown documentation (CONTRIBUTING.md,
CODING_STANDARDS.md, etc.) — no YAML config needed. The framework reads your
existing docs and adapts the AI agents to your project's standards.

For advanced overrides, add an optional .jira-to-pr.yml file.
Markdown rules take priority over YAML.`)
  .version('1.0.0')
  .option('-s, --server <url>', 'Backend server URL', 'http://localhost:8080');

// Pass global --server option to all subcommands
const allCommands = [
  startCommand, statusCommand, listCommand, planCommand,
  approveCommand, cancelCommand, watchCommand,
  detectCommand, onboardCommand, initCommand, markdownCommand
];
allCommands.forEach((cmd) => program.addCommand(cmd));

program.parse();
