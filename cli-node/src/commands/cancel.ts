import { Command } from 'commander';
import chalk from 'chalk';
import { RestClient } from '../client.js';
import { getServerUrl } from '../utils.js';

export const cancelCommand = new Command('cancel')
  .description('Cancel a running workflow')
  .requiredOption('-i, --id <workflowId>', 'Workflow ID (UUID)')
  .action(async (opts, cmd) => {
    const server = getServerUrl(cmd);
    const client = new RestClient(server);

    console.log(chalk.cyan('Cancelling workflow:') + ' ' + opts.id);

    try {
      await client.post('/api/workflows/' + opts.id + '/cancel');
      console.log(chalk.yellow('✓ Workflow cancelled.'));
    } catch (error: any) {
      console.error(chalk.red('✗ Failed to cancel workflow:') + ' ' + error.message);
      process.exitCode = 1;
    }
  });
