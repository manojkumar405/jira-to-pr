import { Command } from 'commander';
import chalk from 'chalk';
import { RestClient } from '../client.js';

export const detectCommand = new Command('detect')
  .description('Auto-detect project rules from existing config files (no YAML needed)')
  .requiredOption('-r, --repo <path>', 'Path to the project repository')
  .action(async (opts, cmd) => {
    const parent = cmd.parent();
    const server = parent?.opts()?.server || 'http://localhost:8080';
    const client = new RestClient(server);

    console.log(chalk.cyan(`\n🔍 Auto-detecting rules from: ${opts.repo}\n`));

    try {
      const result = await client.postJson<any>('/api/workflows/customization/detect', {
        repositoryPath: opts.repo
      });

      if (result.repositoryInfo) {
        const info = result.repositoryInfo;
        console.log(chalk.bold('📦 Project Info:'));
        if (info.primaryLanguage) console.log(`  Language: ${info.primaryLanguage}`);
        if (info.buildTool) console.log(`  Build Tool: ${info.buildTool}`);
        if (info.packageManager) console.log(`  Package Manager: ${info.packageManager}`);
        if (info.ciCdPipeline) console.log(`  CI/CD: ${info.ciCdPipeline}`);
        console.log();
      }

      if (result.codingStandards) {
        const cs = result.codingStandards;
        if (cs.styleGuide || cs.formattingRules || cs.maxLineLength) {
          console.log(chalk.bold('📝 Coding Standards:'));
          if (cs.styleGuide) console.log(`  Style: ${cs.styleGuide}`);
          if (cs.formattingRules) console.log(`  Formatting: ${cs.formattingRules}`);
          if (cs.maxLineLength) console.log(`  Max Line Length: ${cs.maxLineLength}`);
          if (cs.maxMethodLength) console.log(`  Max Method Length: ${cs.maxMethodLength}`);
          console.log();
        }
      }

      if (result.testConfig) {
        const tc = result.testConfig;
        if (tc.framework || tc.mockStrategy) {
          console.log(chalk.bold('🧪 Test Configuration:'));
          if (tc.framework) console.log(`  Framework: ${tc.framework}`);
          if (tc.mockStrategy) console.log(`  Mock Strategy: ${tc.mockStrategy}`);
          if (tc.testStructure) console.log(`  Structure: ${tc.testStructure}`);
          console.log();
        }
      }

      if (result.architectureRules) {
        const ar = result.architectureRules;
        if (ar.allowedDependencies && ar.allowedDependencies.length > 0) {
          console.log(chalk.bold('🏗️  Dependencies:'));
          console.log(`  ${ar.allowedDependencies.length} dependencies detected`);
          console.log();
        }
      }

      if (result.ignorePatterns && result.ignorePatterns.length > 0) {
        console.log(chalk.bold('🚫 Ignore Patterns:'));
        result.ignorePatterns.forEach((p: string) => console.log(`  ${p}`));
        console.log();
      }

      console.log(chalk.green('✅ Auto-detection complete — no YAML file needed!'));
      console.log(chalk.dim('   To use these rules, start a workflow with: jira-to-pr start --repo ' + opts.repo));
    } catch (error: any) {
      console.error(chalk.red(`❌ Error: ${error.message}`));
      process.exit(1);
    }
  });
