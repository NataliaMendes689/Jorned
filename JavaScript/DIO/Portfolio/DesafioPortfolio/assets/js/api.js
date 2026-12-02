
async function fetchProfileData() {
    // JSON próprio, servido junto com a página: editar o arquivo atualiza o portfólio inteiro.
    const url = 'data/profile.json';
    const response = await fetch(url)
    const profileData = await response.json()
    return profileData
}
