import { Command, Option } from 'commander';
import chalk from 'chalk';
import { RestClient, WorkflowResponse } from '../client.js';
import { getServerUrl } from '../utils.js';

export const startCommand = new Command('start')
  .description('Start a new workflow for a Jira ticket')
  .requiredOption('-t, --ticket <id>', 'Jira ticket ID (e.g., PROJ-123)')
  .option('-p, --platform <type>', 'Platform: GITHUB, GITLAB, BITBUCKET', 'GITHUB')
  .option('-r, --repo <path>', 'Path to project repository (loads customization)')
  .option('-s, --source <source>', 'Customization source to use (e.g., YAML_FILE, MARKDOWN_FILE, AI_GENERATED, REMOTE_CONFIG, AUTO_DETECTED). Can be specified multiple times. If not specified, all sources are used.')
  .option('--remote-config <url>', 'Remote config URL to fetch customization from')
  .option('-w, --watch', 'Watch workflow progress until completion')
  .action(async (opts, cmd) => {
    const server = getServerUrl(cmd);
    const client = new RestClient(server);

    console.log(chalk.cyan('Starting workflow for ticket:') + ' ' + chalk.bold(opts.ticket));
    console.log(chalk.cyan('Platform:') + ' ' + chalk.bold(opts.platform.toUpperCase()));
    console.log(chalk.cyan('Server:') + ' ' + server);
    if (opts.repo) {
      console.log(chalk.cyan('Repository:') + ' ' + chalk.bold(opts.repo));
    }
    if (opts.source) {
      const sources = Array.isArray(opts.source) ? opts.source : [opts.source];
      console.log(chalk.cyan('Customization sources:') + ' ' + chalk.bold(sources.join(', ')));
    }
    if (opts.remoteConfig) {
      console.log(chalk.cyan('Remote config:') + ' ' + chalk.bold(opts.remoteConfig));
    }
    console.log();

    try {
      const body: Record<string, any> = {
        jiraTicketId: opts.ticket,
        platform: opts.platform.toUpperCase(),
      };
      if (opts.repo) {
        body.repositoryPath = opts.repo;
      }
      if (opts.source) {
        const sources = Array.isArray(opts.source) ? opts.source : [opts.source];
        body.customizationSources = sources.map((s: string) => s.toUpperCase());
      }
      if (opts.remoteConfig) {
        body.remoteConfigUrl = opts.remoteConfig;
      }
      const workflow = await client.postJson<WorkflowResponse>('/api/workflows', body);

      console.log(chalk.green('✓ Workflow started!'));
      console.log();
      console.log(chalk.bold('Workflow ID:') + ' ' + workflow.id);
      console.log(chalk.bold('Status:') + ' ' + workflow.status);
      console.log();

      if (opts.watch && workflow.id) {
        console.log(chalk.yellow('Watching workflow progress... Press Ctrl+C to stop.'));
        console.log();
        await watchWorkflow(client, workflow.id);
      }
    } catch (error: any) {
      console.error(chalk.red('✗ Failed to start workflow:') + ' ' + error.message);
      process.exitCode = 1;
    }
  });

async function watchWorkflow(client: RestClient, workflowId: string) {
  const delay = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));

  while (true) {
    try {
      const workflow = await client.getJson<WorkflowResponse>('/api/workflows/' + workflowId);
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
        console.log(chalk.magenta("Run: jira-to-pr approve --id " + workflowId));
        break;
      }

      await delay(3_000);
    } catch (error: any) {
      console.log();
      console.error(chalk.red('Error watching workflow:') + ' ' + error.message);
      break;
    }
  }
}
