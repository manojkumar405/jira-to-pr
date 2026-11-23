import { Command } from 'commander';
import chalk from 'chalk';
import { writeFileSync } from 'fs';
import { execSync } from 'child_process';
import { RestClient } from '../client.js';
import { getServerUrl } from '../utils.js';

export const planCommand = new Command('plan')
  .description('View the generated plan in HTML format')
  .requiredOption('-i, --id <workflowId>', 'Workflow ID (UUID)')
  .option('-o, --output <file>', 'Save plan to file instead of opening in browser')
  .option('-b, --browser', 'Open plan in default browser')
  .action(async (opts, cmd) => {
    const server = getServerUrl(cmd);
    const client = new RestClient(server);

    const planFile = opts.output || `plan_${opts.id}.html`;

    console.log(chalk.cyan('Fetching plan for workflow:') + ' ' + opts.id);

    try {
      const html = await client.getHtml('/api/workflows/' + opts.id + '/plan');
      writeFileSync(planFile, html, 'utf-8');
      console.log(chalk.green('✓ Plan saved to:') + ' ' + planFile);

      if (opts.browser || !opts.output) {
        openInBrowser(planFile);
      }
    } catch (error: any) {
      console.error(chalk.red('✗ Failed to fetch plan:') + ' ' + error.message);
      process.exitCode = 1;
    }
  });

function openInBrowser(filePath: string) {
  try {
    const os = process.platform;
    let cmd: string;
    if (os === 'darwin') {
      cmd = `open "${filePath}"`;
    } else if (os === 'win32') {
      cmd = `start "" "${filePath}"`;
    } else {
      cmd = `xdg-open "${filePath}"`;
    }
    execSync(cmd, { stdio: 'ignore' });
    console.log(chalk.green('Opening plan in default browser...'));
  } catch {
    console.error(chalk.red('Could not open browser.'));
    console.log(chalk.gray('Open the file manually: ' + filePath));
  }
}
