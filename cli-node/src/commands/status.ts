import { Command } from 'commander';
import chalk from 'chalk';
import { RestClient, WorkflowResponse } from '../client.js';
import { getServerUrl } from '../utils.js';

export const statusCommand = new Command('status')
  .description('Check the status of a workflow')
  .requiredOption('-i, --id <workflowId>', 'Workflow ID (UUID)')
  .action(async (opts, cmd) => {
    const server = getServerUrl(cmd);
    const client = new RestClient(server);

    try {
      const workflow = await client.getJson<WorkflowResponse>('/api/workflows/' + opts.id);

      console.log();
      console.log(chalk.bold('Workflow:') + ' ' + workflow.id);
      console.log(chalk.bold('Ticket:') + ' ' + workflow.jiraTicketId);
      console.log(chalk.bold('Platform:') + ' ' + workflow.platformType);
      console.log(chalk.bold('Status:') + ' ' + statusColor(workflow.status));
      console.log(chalk.bold('Created:') + ' ' + workflow.createdAt);
      if (workflow.completedAt) {
        console.log(chalk.bold('Completed:') + ' ' + workflow.completedAt);
      }
      console.log();

      // Status message
      switch (workflow.status) {
        case 'COMPLETED':
          console.log(chalk.green('✓ Workflow completed successfully!'));
          break;
        case 'FAILED':
          console.log(chalk.red('✗ Workflow failed. Check logs for details.'));
          break;
        case 'CANCELLED':
          console.log(chalk.gray('⊘ Workflow was cancelled.'));
          break;
        case 'WAITING_FOR_APPROVAL':
          console.log(chalk.magenta('⏸ Waiting for human approval.'));
          console.log(chalk.magenta("Run: jira-to-pr approve --id " + opts.id));
          break;
        default:
          console.log(chalk.yellow('⏳ Workflow in progress: ' + workflow.status));
      }

      // Show steps if available
      if (workflow.steps && workflow.steps.length > 0) {
        console.log();
        console.log(chalk.bold('Steps:'));
        workflow.steps.forEach((step, i) => {
          const stepIndicator = step.status === 'COMPLETED' ? chalk.green('✓')
            : step.status === 'FAILED' ? chalk.red('✗')
            : step.status === 'IN_PROGRESS' ? chalk.yellow('⏳')
            : chalk.gray('○');

          const confidence = step.confidenceScore !== undefined
            ? chalk.cyan(` (${step.confidenceScore}%)`)
            : '';

          console.log(`  ${stepIndicator} ${i + 1}. ${step.agentType}${confidence} — ${step.status}`);
        });
      }
    } catch (error: any) {
      console.error(chalk.red('✗ Failed to get workflow status:') + ' ' + error.message);
      process.exitCode = 1;
    }
  });

function statusColor(status: string): string {
  switch (status) {
    case 'COMPLETED': return chalk.green(status);
    case 'FAILED': return chalk.red(status);
    case 'CANCELLED': return chalk.gray(status);
    case 'WAITING_FOR_APPROVAL': return chalk.magenta(status);
    default: return chalk.yellow(status);
  }
}
