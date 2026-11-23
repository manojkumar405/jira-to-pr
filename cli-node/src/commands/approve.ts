import { Command } from 'commander';
import chalk from 'chalk';
import { RestClient } from '../client.js';
import { getServerUrl } from '../utils.js';

export const approveCommand = new Command('approve')
  .description('Approve a workflow to proceed past a human approval gate')
  .requiredOption('-i, --id <workflowId>', 'Workflow ID (UUID)')
  .action(async (opts, cmd) => {
    const server = getServerUrl(cmd);
    const client = new RestClient(server);

    console.log(chalk.cyan('Approving workflow:') + ' ' + opts.id);

    try {
      await client.post('/api/workflows/' + opts.id + '/approve');
      console.log(chalk.green('✓ Workflow approved! The agent will continue execution.'));
    } catch (error: any) {
      console.error(chalk.red('✗ Failed to approve workflow:') + ' ' + error.message);
      process.exitCode = 1;
    }
  });
