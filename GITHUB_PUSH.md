# Push to GitHub (do not use the web “Upload files” UI)

GitHub’s website limits uploads to **100 files per batch**. This repo has **~57 source files** when using `.gitignore`, but **hundreds** if you include `build/`, `.gradle/`, or `.env`.

Use **Git in the terminal** instead:

```bash
cd keyra-java-sdk

git add .
git status   # should NOT list build/, .gradle/, .env

git commit -m "Initial release: KEYRA Java SDK (authorize/verify)"

git branch -M main
git remote add origin git@github.com:Ciright-Inc/keyra-java-sdk.git
git push -u origin main
```

Replace `Ciright-Inc/keyra-java-sdk` with your org/repo name.
