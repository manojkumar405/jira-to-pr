import { Command } from 'commander';
import chalk from 'chalk';
import { RestClient, WorkflowResponse } from '../client.js';
import { getServerUrl } from '../utils.js';

export const watchCommand = new Command('watch')
  .description('Watch workflow progress in real-time')
  .requiredOption('-i, --id <workflowId>', 'Workflow ID (UUID)')
  .option('-d, --delay <seconds>', 'Polling interval in seconds', '3')
  .action(async (opts, cmd) => {
    const server = getServerUrl(cmd);
    const client = new RestClient(server);
    const delayMs = parseInt(opts.delay, 10) * 1000;

    console.log(chalk.cyan('Watching workflow:') + ' ' + opts.id);
    console.log(chalk.gray(`Polling every ${opts.delay}s. Press Ctrl+C to stop.`));
    console.log();

    const delay = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));

    while (true) {
      try {
        const workflow = await client.getJson<WorkflowResponse>('/api/workflows/' + opts.id);
        const status = workflow.status;

        // Status indicator
        let indicator = '⏳';
        let color = chalk.yellow;
        switch (status) {
          case 'COMPLETED':
            indicator = '✓';
            color = chalk.green;
            break;
          case 'FAILED':
            indicator = '✗';
            color = chalk.red;
            break;
          case 'CANCELLED':
            indicator = '⊘';
            color = chalk.gray;
            break;
          case 'WAITING_FOR_APPROVAL':
            indicator = '⏸';
            color = chalk.magenta;
            break;
          default:
            indicator = '⏳';
            color = chalk.yellow;
        }

        process.stdout.write(`\r${indicator} ${color(status)}`);

        if (workflow.steps && workflow.steps.length > 0) {
          const lastStep = workflow.steps[workflow.steps.length - 1];
          process.stdout.write(`  — ${lastStep.agentType}`);
        }
        process.stdout.write('            ');

        // Terminal states
        if (['COMPLETED', 'FAILED', 'CANCELLED'].includes(status)) {
          console.log();
          if (status === 'COMPLETED') {
            console.log(chalk.green('✓ Workflow completed successfully!'));
          } else if (status === 'FAILED') {
            console.log(chalk.red('✗ Workflow failed.'));
          } else {
            console.log(chalk.gray('⊘ Workflow was cancelled.'));
          }
          break;
        }

        // Approval prompt
        if (status === 'WAITING_FOR_APPROVAL') {
          console.log();
          console.log(chalk.magenta('⏸ Waiting for human approval.'));
          console.log(chalk.magenta(`Run: jira-to-pr approve --id ${opts.id}`));
          break;
        }

        await delay(delayMs);
      } catch (error: any) {
        console.log();
        console.error(chalk.red('Error watching workflow:') + ' ' + error.message);
        break;
      }
    }
  });
