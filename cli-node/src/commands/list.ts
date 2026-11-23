import { Command } from 'commander';
import chalk from 'chalk';
import { RestClient, WorkflowResponse } from '../client.js';
import { getServerUrl } from '../utils.js';

export const listCommand = new Command('list')
  .description('List all workflows')
  .option('-r, --raw', 'Output raw JSON instead of formatted table')
  .action(async (opts, cmd) => {
    const server = getServerUrl(cmd);
    const client = new RestClient(server);

    try {
      const workflows = await client.getJson<WorkflowResponse[]>('/api/workflows');

      if (opts.raw) {
        console.log(JSON.stringify(workflows, null, 2));
      } else {
        printWorkflowTable(workflows);
      }
    } catch (error: any) {
      console.error(chalk.red('✗ Failed to list workflows:') + ' ' + error.message);
      process.exitCode = 1;
    }
  });

function printWorkflowTable(workflows: WorkflowResponse[]) {
  if (workflows.length === 0) {
    console.log();
    console.log(chalk.gray('No workflows found.'));
    return;
  }

  console.log();
  console.log(chalk.bold('WORKFLOWS'));
  console.log(chalk.gray('─'.repeat(72)));

  // Header
  console.log(
    chalk.cyan(
      `${truncate('ID', 36)}  ${truncate('TICKET', 14)}  ${truncate('STATUS', 22)}`
    )
  );
  console.log(chalk.gray('─'.repeat(72)));

  // Rows
  workflows.forEach((w) => {
    const statusDisplay = statusIcon(w.status) + ' ' + w.status;
    console.log(
      `${truncate(w.id, 36)}  ${truncate(w.jiraTicketId, 14)}  ${truncate(statusDisplay, 22)}`
    );
  });

  console.log(chalk.gray('─'.repeat(72)));
  console.log(chalk.gray(`Total: ${workflows.length} workflow(s)`));
  console.log();
}

function statusIcon(status: string): string {
  switch (status) {
    case 'COMPLETED': return chalk.green('✓');
    case 'FAILED': return chalk.red('✗');
    case 'CANCELLED': return chalk.gray('⊘');
    case 'WAITING_FOR_APPROVAL': return chalk.magenta('⏸');
    default: return chalk.yellow('⏳');
  }
}

function truncate(s: string, maxLen: number): string {
  if (!s) return '';
  if (s.length <= maxLen) return s.padEnd(maxLen);
  return (s.slice(0, maxLen - 3) + '...').padEnd(maxLen);
}
