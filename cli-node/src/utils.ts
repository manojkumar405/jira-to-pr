import { Command } from 'commander';

/**
 * Get the server URL from the parent program's options.
 * Commander.js passes the command instance as the second argument to action handlers.
 */
export function getServerUrl(cmd: Command): string {
  const parent = cmd.parent;
  if (parent) {
    const opts = parent.opts();
    if (opts && typeof opts.server === 'string') {
      return opts.server;
    }
  }
  return 'http://localhost:8080';
}
