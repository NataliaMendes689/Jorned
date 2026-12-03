import prompt from "prompt";

import promptSchemaMain from "./prompts-schema/prompt-schema-main.js";
import createQRCode from "./services/qr-code/create.js";
import createPassword from "./services/password/create.js";

/** Entry point: asks which tool to run and delegates to its service layer. */
async function main() {
  prompt.get(promptSchemaMain, async (err, choose) => {
    if (err) {
      console.log(err.message);
      return;
    }

    if (choose.select == 1) await createQRCode();
    if (choose.select == 2) await createPassword();
  });

  prompt.start();
}

main();
