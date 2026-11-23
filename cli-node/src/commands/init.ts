import { Command } from 'commander';
import chalk from 'chalk';
import fs from 'fs';
import path from 'path';
import readline from 'readline';

export const initCommand = new Command('init')
  .description('Interactive wizard to create .jira-to-pr.yml (like npm init)')
  .option('-r, --repo <path>', 'Path to the project repository', '.')
  .action(async (opts: { repo: string }) => {
    const rl = readline.createInterface({
      input: process.stdin,
      output: process.stdout
    });

    const question = (prompt: string): Promise<string> => {
      return new Promise((resolve) => {
        rl.question(prompt, (answer: string) => resolve(answer.trim()));
      });
    };

    const askWithDefault = (prompt: string, defaultVal: string): Promise<string> => {
      return question(`${prompt} [${defaultVal}]: `).then(ans => ans || defaultVal);
    };

    console.log(chalk.cyan(`\n🚀 Jira-to-PR Configuration Wizard\n`));
    console.log(chalk.dim(`   Repository: ${opts.repo}\n`));

    try {
      const projectName = await askWithDefault('Project name', path.basename(opts.repo));
      const description = await question('Project description (optional)');

      console.log();
      console.log(chalk.bold('📝 Coding Standards'));
      const styleGuide = await question('Style guide (e.g., Google Java Style, Airbnb JS)');
      const maxLineLength = await question('Max line length (e.g., 120)');
      const maxMethodLength = await question('Max method length (e.g., 50)');

      console.log();
      console.log(chalk.bold('🏗️  Architecture'));
      const layerStructure = await question('Layer structure (e.g., controller-service-repository)');
      const designPatterns = await question('Design patterns to use (e.g., strategy, factory)');

      console.log();
      console.log(chalk.bold('🧪 Testing'));
      const testFramework = await question('Test framework (e.g., JUnit 5, Jest, pytest)');
      const mockStrategy = await question('Mock strategy (e.g., Mockito, Jest mocks)');
      const coverageThreshold = await askWithDefault('Coverage threshold (%)', '80');

      console.log();
      console.log(chalk.bold('🔍 Code Review'));
      const focusAreas = await question('Review focus areas (e.g., security, performance)');
      const minConfidence = await askWithDefault('Minimum confidence score (%)', '80');

      const yaml: string[] = [];
      yaml.push(`projectName: ${projectName}`);
      if (description) yaml.push(`description: "${description}"`);
      yaml.push('');
      yaml.push('codingStandards:');
      if (styleGuide) yaml.push(`  styleGuide: "${styleGuide}"`);
      if (maxLineLength) yaml.push(`  maxLineLength: ${parseInt(maxLineLength)}`);
      if (maxMethodLength) yaml.push(`  maxMethodLength: ${parseInt(maxMethodLength)}`);
      yaml.push('');
      yaml.push('architectureRules:');
      if (layerStructure) yaml.push(`  layerStructure: "${layerStructure}"`);
      if (designPatterns) yaml.push(`  designPatterns: "${designPatterns}"`);
      yaml.push('');
      yaml.push('testConfig:');
      if (testFramework) yaml.push(`  framework: "${testFramework}"`);
      if (mockStrategy) yaml.push(`  mockStrategy: "${mockStrategy}"`);
      yaml.push(`  coverageThreshold: ${parseInt(coverageThreshold)}`);
      yaml.push('');
      yaml.push('codeReviewConfig:');
      if (focusAreas) yaml.push(`  focusAreas: "${focusAreas}"`);
      yaml.push(`  minConfidenceScore: ${parseInt(minConfidence)}`);

      const yamlContent = yaml.join('\n') + '\n';

      const outputPath = path.isAbsolute(opts.repo)
        ? path.join(opts.repo, '.jira-to-pr.yml')
        : path.join(process.cwd(), opts.repo, '.jira-to-pr.yml');

      fs.writeFileSync(outputPath, yamlContent, 'utf-8');

      rl.close();

      console.log();
      console.log(chalk.green(`✅ Created: ${outputPath}`));
      console.log();
      console.log(chalk.bold('Preview:'));
      console.log(chalk.dim(yamlContent));
      console.log();
      console.log(chalk.green('🎉 Your project is now configured for Jira-to-PR!'));
      console.log(chalk.dim('   Start a workflow with: jira-to-pr start --repo ' + opts.repo));

    } catch (error: any) {
      rl.close();
      console.error(chalk.red(`\n❌ Error: ${error.message}`));
      process.exit(1);
    }
  });
