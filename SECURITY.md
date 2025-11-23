# Security Guidelines

## API Key Management

This project uses the Gemini API for AI chatbot functionality. **NEVER commit API keys to version control.**

### Setup Instructions

1. **Copy the template file:**
   ```bash
   cp local.properties.example local.properties
   ```

2. **Add your API key:**
   - Open `local.properties`
   - Replace `your_api_key_here` with your actual Gemini API key
   - Get your key from: https://makersuite.google.com/app/apikey

3. **Verify .gitignore:**
   - Ensure `local.properties` is listed in `.gitignore`
   - This file should NEVER be committed

### Files That Should NEVER Be Committed

- `local.properties` - Contains SDK path and API keys
- `gradle.properties` - May contain sensitive build configuration
- `*.keystore` / `*.jks` - Signing keys
- `.env` files - Environment variables
- Any file containing API keys, passwords, or credentials

### How API Keys Are Used

1. **Android App:**
   - API key is read from `local.properties`
   - Injected into BuildConfig at compile time
   - Used by ChatbotService for Gemini API calls

2. **Backend Service:**
   - Reads from environment variable `GEMINI_API_KEY`
   - Falls back to system property
   - Falls back to empty string (uses local responses)

### Environment Variables (Production)

For production deployment, set environment variables:

```bash
export GEMINI_API_KEY="your_api_key_here"
```

Or use your hosting platform's secrets management:
- Heroku: Config Vars
- AWS: Secrets Manager
- Google Cloud: Secret Manager
- Docker: Environment variables in docker-compose.yml

### If You Accidentally Commit an API Key

1. **Immediately revoke the key** at https://makersuite.google.com/app/apikey
2. **Generate a new key**
3. **Update your local.properties**
4. **Remove from git history:**
   ```bash
   git filter-branch --force --index-filter \
     "git rm --cached --ignore-unmatch local.properties" \
     --prune-empty --tag-name-filter cat -- --all
   ```
5. **Force push** (if already pushed to remote)

### Best Practices

- ✅ Use environment variables for production
- ✅ Use local.properties for development
- ✅ Keep .gitignore up to date
- ✅ Use secrets management services
- ✅ Rotate API keys regularly
- ✅ Use different keys for dev/staging/prod
- ❌ Never hardcode API keys in source code
- ❌ Never commit local.properties
- ❌ Never share API keys in chat/email
- ❌ Never log API keys

### Checking for Exposed Keys

Before committing, always check:

```bash
# Search for potential API keys
git grep -i "api_key\|apikey\|gemini"

# Check what will be committed
git diff --cached

# Verify .gitignore is working
git status --ignored
```

## Reporting Security Issues

If you discover a security vulnerability, please email: [your-email@example.com]

Do NOT create a public GitHub issue for security vulnerabilities.
