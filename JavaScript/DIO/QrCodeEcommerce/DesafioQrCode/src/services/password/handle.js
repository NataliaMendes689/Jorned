import permittedCharacters from "./utils/permitted-characters.js";

async function handle() {
  const characters = await permittedCharacters();
  const passwordLength = Number(process.env.PASSWORD_LENGTH);
  let password = "";

  for (let i = 0; i < passwordLength; i++) {
    const index = Math.floor(Math.random() * characters.length);
    password += characters[index];
  }

  return password;
}

export default handle;
