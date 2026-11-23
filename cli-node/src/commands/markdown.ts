import { Command } from 'commander';
import chalk from 'chalk';
import { RestClient } from '../client.js';

export const markdownCommand = new Command('markdown')
  .description('Parse Markdown docs to extract project rules (PRIMARY customization method)\n'
    + 'The framework reads your CONTRIBUTING.md, CODING_STANDARDS.md, ARCHITECTURE.md,\n'
    + 'and other Markdown files to customize AI agent behavior — no YAML config needed.\n'
    + 'Markdown rules take priority over .jira-to-pr.yml overrides.')
  .requiredOption('-r, --repo <path>', 'Path to the project repository')
  .option('--raw', 'Output raw JSON instead of formatted display')
  .action(async (opts, cmd) => {
    const parent = cmd.parent();
    const server = parent?.opts()?.server || 'http://localhost:8080';
    const client = new RestClient(server);

    console.log(chalk.cyan(`\n📖 Parsing Markdown files in: ${opts.repo}\n`));

    try {
      const result = await client.postJson<any>('/api/workflows/customization/parse-markdown', {
        repositoryPath: opts.repo
      });

      if (opts.raw) {
        console.log(JSON.stringify(result, null, 2));
        return;
      }

      if (result.globalInstructions) {
        console.log(chalk.bold('📋 Global Instructions:'));
        console.log(`  ${result.globalInstructions.split('\n').slice(0, 5).join('\n  ')}${result.globalInstructions.split('\n').length > 5 ? '...' : ''}`);
        console.log();
      }

      if (result.codingStandards) {
        const cs = result.codingStandards;
        if (cs.styleGuide || cs.namingConventions || cs.formattingRules || cs.maxLineLength) {
          console.log(chalk.bold('📝 Coding Standards:'));
          if (cs.styleGuide) {
            const lines = cs.styleGuide.split('\n').filter((l: string) => l.trim());
            console.log(`  Style Guide (${lines.length} lines extracted)`);
          }
          if (cs.namingConventions) console.log(`  Naming: ${cs.namingConventions.split('\n')[0].trim()}`);
          if (cs.formattingRules) console.log(`  Formatting: ${cs.formattingRules.split('\n')[0].trim()}`);
          if (cs.maxLineLength) console.log(`  Max Line Length: ${cs.maxLineLength}`);
          if (cs.maxMethodLength) console.log(`  Max Method Length: ${cs.maxMethodLength}`);
          if (cs.maxClassLength) console.log(`  Max Class Length: ${cs.maxClassLength}`);
          if (cs.bannedPatterns && cs.bannedPatterns.length > 0) {
            console.log(`  Banned Patterns: ${cs.bannedPatterns.length} found`);
            cs.bannedPatterns.slice(0, 3).forEach((p: string) => console.log(`    - ${p}`));
            if (cs.bannedPatterns.length > 3) console.log(`    ... and ${cs.bannedPatterns.length - 3} more`);
          }
          console.log();
        }
      }

      if (result.architectureRules) {
        const ar = result.architectureRules;
        if (ar.layerStructure || ar.dependencyRules || ar.designPatterns) {
          console.log(chalk.bold('🏗️  Architecture Rules:'));
          if (ar.layerStructure) console.log(`  Layer Structure: ${ar.layerStructure.split('\n')[0].trim()}`);
          if (ar.dependencyRules) console.log(`  Dependencies: ${ar.dependencyRules.split('\n')[0].trim()}`);
          if (ar.designPatterns) console.log(`  Design Patterns: ${ar.designPatterns.split('\n')[0].trim()}`);
          if (ar.securityRequirements) console.log(`  Security: ${ar.securityRequirements.split('\n')[0].trim()}`);
          if (ar.apiConventions) console.log(`  API: ${ar.apiConventions.split('\n')[0].trim()}`);
          console.log();
        }
      }

      if (result.testConfig) {
        const tc = result.testConfig;
        if (tc.testStructure || tc.framework || tc.coverageThreshold) {
          console.log(chalk.bold('🧪 Test Configuration:'));
          if (tc.framework) console.log(`  Framework: ${tc.framework}`);
          if (tc.coverageThreshold) console.log(`  Coverage Threshold: ${tc.coverageThreshold}%`);
          if (tc.mockStrategy) console.log(`  Mock Strategy: ${tc.mockStrategy.split('\n')[0].trim()}`);
          if (tc.testNamingConvention) console.log(`  Naming: ${tc.testNamingConvention.split('\n')[0].trim()}`);
          console.log();
        }
      }

      if (result.codeReviewConfig) {
        const cr = result.codeReviewConfig;
        if (cr.focusAreas || cr.securityChecks || cr.performanceChecks) {
          console.log(chalk.bold('🔍 Code Review Rules:'));
          if (cr.focusAreas) console.log(`  Focus: ${cr.focusAreas.split('\n')[0].trim()}`);
          if (cr.securityChecks) console.log(`  Security: ${cr.securityChecks.split('\n')[0].trim()}`);
          if (cr.performanceChecks) console.log(`  Performance: ${cr.performanceChecks.split('\n')[0].trim()}`);
          if (cr.styleChecks) console.log(`  Style: ${cr.styleChecks.split('\n')[0].trim()}`);
          console.log();
        }
      }

      if (result.repositoryInfo) {
        const ri = result.repositoryInfo;
        if (ri.branchStrategy || ri.prTemplate || ri.ciCdPipeline) {
          console.log(chalk.bold('🔄 PR Process:'));
          if (ri.branchStrategy) console.log(`  Branch Strategy: ${ri.branchStrategy.split('\n')[0].trim()}`);
          if (ri.prTemplate) console.log(`  PR Template: ${ri.prTemplate.split('\n')[0].trim()}`);
          if (ri.ciCdPipeline) console.log(`  CI/CD: ${ri.ciCdPipeline.split('\n')[0].trim()}`);
          console.log();
        }
      }

      // Count total fields
      let fieldCount = 0;
      if (result.globalInstructions) fieldCount++;
      if (result.codingStandards?.styleGuide) fieldCount++;
      if (result.codingStandards?.namingConventions) fieldCount++;
      if (result.codingStandards?.maxLineLength) fieldCount++;
      if (result.codingStandards?.bannedPatterns?.length) fieldCount++;
      if (result.architectureRules?.layerStructure) fieldCount++;
      if (result.architectureRules?.dependencyRules) fieldCount++;
      if (result.testConfig?.testStructure) fieldCount++;
      if (result.testConfig?.coverageThreshold) fieldCount++;
      if (result.codeReviewConfig?.focusAreas) fieldCount++;
      if (result.repositoryInfo?.branchStrategy) fieldCount++;
      if (result.repositoryInfo?.prTemplate) fieldCount++;

      console.log(chalk.green(`✅ Extracted ${fieldCount} customization fields from Markdown files`));
      console.log(chalk.dim('   Supported files: CONTRIBUTING.md, CODING_STANDARDS.md, DEVELOPMENT.md,'));
      console.log(chalk.dim('   ARCHITECTURE.md, CODE_REVIEW.md, TESTING.md, README.md, and more'));
      console.log(chalk.dim(''));
      console.log(chalk.dim('   These rules are the PRIMARY customization source — they override'));
      console.log(chalk.dim('   any .jira-to-pr.yml file. No YAML config needed!'));
      console.log(chalk.dim('   Applied automatically when you run: jira-to-pr start --repo ' + opts.repo));
    } catch (error: any) {
      console.error(chalk.red(`❌ Error: ${error.message}`));
      process.exit(1);
    }
  });
