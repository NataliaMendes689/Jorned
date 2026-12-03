#!/usr/bin/env node
import { createInterface } from 'node:readline/promises';
import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { stdin, stdout, env, argv } from 'node:process';
import { run } from '../src/cli.js';

const rl = createInterface({ input: stdin, output: stdout, terminal: stdin.isTTY });
const lines = rl[Symbol.asyncIterator]();

const io = {
  env,
  write: (text) => stdout.write(text),
  ask: async (question) => {
    stdout.write(question);
    const { value = '' } = await lines.next();
    return value;
  },
  readFile: (file) => readFile(file, 'utf8'),
  writeFile: (file, content) => writeFile(file, content, 'utf8'),
  mkdir: (dir) => mkdir(dir, { recursive: true }),
};

process.exitCode = await run(argv.slice(2), io);
rl.close();
