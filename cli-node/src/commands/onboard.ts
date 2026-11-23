import { Command } from 'commander';
import chalk from 'chalk';
import fs from 'fs';
import path from 'path';
import { RestClient } from '../client.js';

export const onboardCommand = new Command('onboard')
  .description('AI scans your repo and generates a suggested .jira-to-pr.yml for review')
  .requiredOption('-r, --repo <path>', 'Path to the project repository')
  .option('-o, --output <file>', 'Output file path', '.jira-to-pr.yml')
  .action(async (opts, cmd) => {
    const parent = cmd.parent();
    const server = parent?.opts()?.server || 'http://localhost:8080';
    const client = new RestClient(server);

    console.log(chalk.cyan(`\n🤖 AI-powered onboarding for: ${opts.repo}\n`));
    console.log(chalk.dim('   The AI will analyze your repo structure, config files, and code patterns...'));
    console.log(chalk.dim('   This may take a moment.\n'));

    try {
      const result = await client.postJson<any>('/api/workflows/customization/generate', {
        repositoryPath: opts.repo
      });

      const yamlContent = customizationToYaml(result);

      const outputPath = path.isAbsolute(opts.output)
        ? opts.output
        : path.join(opts.repo, opts.output);

      fs.writeFileSync(outputPath, yamlContent, 'utf-8');

      console.log(chalk.green(`✅ Generated customization file: ${outputPath}`));
      console.log();
      console.log(chalk.bold('Preview:'));
      console.log(chalk.dim(yamlContent));
      console.log();
      console.log(chalk.yellow('⚠️  Please review the generated file before using it.'));
      console.log(chalk.dim('   Edit it to adjust any rules, then start a workflow with:'));
      console.log(chalk.dim(`   jira-to-pr start --repo ${opts.repo}`));
    } catch (error: any) {
      console.error(chalk.red(`❌ Error: ${error.message}`));
      process.exit(1);
    }
  });

function customizationToYaml(obj: any): string {
  const lines: string[] = [];

  if (obj.projectName) lines.push(`projectName: ${obj.projectName}`);
  if (obj.description) lines.push(`description: ${obj.description}`);
  if (obj.globalInstructions) lines.push(`globalInstructions: ${obj.globalInstructions}`);

  if (obj.codingStandards && hasContent(obj.codingStandards)) {
    lines.push('');
    lines.push('codingStandards:');
    const cs = obj.codingStandards;
    if (cs.styleGuide) lines.push(`  styleGuide: "${cs.styleGuide}"`);
    if (cs.namingConventions) lines.push(`  namingConventions: "${cs.namingConventions}"`);
    if (cs.formattingRules) lines.push(`  formattingRules: "${cs.formattingRules}"`);
    if (cs.documentationRequirements) lines.push(`  documentationRequirements: "${cs.documentationRequirements}"`);
    if (cs.importOrder) lines.push(`  importOrder: "${cs.importOrder}"`);
    if (cs.maxLineLength) lines.push(`  maxLineLength: ${cs.maxLineLength}`);
    if (cs.maxMethodLength) lines.push(`  maxMethodLength: ${cs.maxMethodLength}`);
    if (cs.maxClassLength) lines.push(`  maxClassLength: ${cs.maxClassLength}`);
    if (cs.bannedPatterns && cs.bannedPatterns.length) {
      lines.push('  bannedPatterns:');
      cs.bannedPatterns.forEach((p: string) => lines.push(`    - "${p}"`));
    }
    if (cs.requiredAnnotations && cs.requiredAnnotations.length) {
      lines.push('  requiredAnnotations:');
      cs.requiredAnnotations.forEach((a: string) => lines.push(`    - "${a}"`));
    }
  }

  if (obj.architectureRules && hasContent(obj.architectureRules)) {
    lines.push('');
    lines.push('architectureRules:');
    const ar = obj.architectureRules;
    if (ar.layerStructure) lines.push(`  layerStructure: "${ar.layerStructure}"`);
    if (ar.dependencyRules) lines.push(`  dependencyRules: "${ar.dependencyRules}"`);
    if (ar.designPatterns) lines.push(`  designPatterns: "${ar.designPatterns}"`);
    if (ar.allowedDependencies && ar.allowedDependencies.length) {
      lines.push('  allowedDependencies:');
      ar.allowedDependencies.forEach((d: string) => lines.push(`    - "${d}"`));
    }
    if (ar.bannedDependencies && ar.bannedDependencies.length) {
      lines.push('  bannedDependencies:');
      ar.bannedDependencies.forEach((d: string) => lines.push(`    - "${d}"`));
    }
  }

  if (obj.testConfig && hasContent(obj.testConfig)) {
    lines.push('');
    lines.push('testConfig:');
    const tc = obj.testConfig;
    if (tc.framework) lines.push(`  framework: "${tc.framework}"`);
    if (tc.testNamingConvention) lines.push(`  testNamingConvention: "${tc.testNamingConvention}"`);
    if (tc.mockStrategy) lines.push(`  mockStrategy: "${tc.mockStrategy}"`);
    if (tc.coverageThreshold) lines.push(`  coverageThreshold: ${tc.coverageThreshold}`);
    if (tc.requireIntegrationTests !== undefined) lines.push(`  requireIntegrationTests: ${tc.requireIntegrationTests}`);
    if (tc.requireUnitTests !== undefined) lines.push(`  requireUnitTests: ${tc.requireUnitTests}`);
    if (tc.testStructure) lines.push(`  testStructure: "${tc.testStructure}"`);
  }

  if (obj.codeReviewConfig && hasContent(obj.codeReviewConfig)) {
    lines.push('');
    lines.push('codeReviewConfig:');
    const cr = obj.codeReviewConfig;
    if (cr.focusAreas) lines.push(`  focusAreas: "${cr.focusAreas}"`);
    if (cr.securityChecks) lines.push(`  securityChecks: "${cr.securityChecks}"`);
    if (cr.performanceChecks) lines.push(`  performanceChecks: "${cr.performanceChecks}"`);
    if (cr.minConfidenceScore) lines.push(`  minConfidenceScore: ${cr.minConfidenceScore}`);
    if (cr.requiredChecks && cr.requiredChecks.length) {
      lines.push('  requiredChecks:');
      cr.requiredChecks.forEach((c: string) => lines.push(`    - "${c}"`));
    }
  }

  if (obj.ignorePatterns && obj.ignorePatterns.length) {
    lines.push('');
    lines.push('ignorePatterns:');
    obj.ignorePatterns.forEach((p: string) => lines.push(`  - "${p}"`));
  }

  if (obj.repositoryInfo && hasContent(obj.repositoryInfo)) {
    lines.push('');
    lines.push('repositoryInfo:');
    const ri = obj.repositoryInfo;
    if (ri.primaryLanguage) lines.push(`  primaryLanguage: "${ri.primaryLanguage}"`);
    if (ri.buildTool) lines.push(`  buildTool: "${ri.buildTool}"`);
    if (ri.packageManager) lines.push(`  packageManager: "${ri.packageManager}"`);
    if (ri.ciCdPipeline) lines.push(`  ciCdPipeline: "${ri.ciCdPipeline}"`);
    if (ri.branchStrategy) lines.push(`  branchStrategy: "${ri.branchStrategy}"`);
    if (ri.prTemplate) lines.push(`  prTemplate: "${ri.prTemplate}"`);
  }

  return lines.join('\n') + '\n';
}

function hasContent(obj: any): boolean {
  return obj && Object.values(obj).some(v =>
    v !== null && v !== undefined && v !== '' &&
    !(Array.isArray(v) && v.length === 0)
  );
}
