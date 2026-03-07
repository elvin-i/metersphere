# Agent Guidelines for MeterSphere

This document provides guidelines for agentic coding agents working in the MeterSphere repository.

## Project Overview

MeterSphere is an open-source continuous testing platform with:
- **Frontend**: Vue 3 + TypeScript + Vite (in `/frontend`)
- **Backend**: Java 21 + Spring Boot 3.5.7 (in `/backend`)

---

## Build & Development Commands

### Frontend (Vue 3)

```bash
cd frontend

# Install dependencies (uses pnpm)
pnpm install

# Development server (port 5173)
pnpm dev

# Type checking only
pnpm type:check

# Lint
pnpm lint          # ESLint + Stylelint
pnpm lint:styles   # Styles only

# Build
pnpm build              # Production
pnpm build:local        # Local dev
pnpm build:localProd    # Local prod
pnpm preview            # Preview
```

**Note**: No test framework configured in frontend.

### Backend (Java Spring Boot)

```bash
cd backend

# Build
mvn clean install -DskipTests

# Run specific test class
mvn test -Dtest=TestClassName

# Run specific test method
mvn test -Dtest=TestClassName#testMethodName

# Run tests with coverage
mvn test jacoco:report
```

---

## Code Style Guidelines

### Frontend (TypeScript + Vue)

#### TypeScript
- **Strict mode** enabled in `tsconfig.json`
- Use explicit types; avoid `any`
- Use `interface` for object shapes, `type` for unions/aliases
- Prefer `unknown` over `any`

#### Naming Conventions
- **Components**: PascalCase (`UserForm.vue`, `TaskTable.vue`)
- **Files**: camelCase (`useUser.ts`, `formatDate.ts`)
- **Props/Events**: camelCase in code, kebab-case in templates
- **Constants**: SCREAMING_SNAKE_CASE

#### Vue 3 Composition API
- Use `<script setup lang="ts">`
- Use `defineProps` and `defineEmits` with type support
- Prefer `ref` for primitives, `reactive` for objects
- Use `computed` for derived state

#### Imports (enforced by ESLint)
Order:
1. Node built-ins (vue, vue-router, pinia, etc.)
2. Static assets (`@/assets`)
3. Vue components (`@/components/*`, `*.vue`)
4. Project modules (`@/api`, `@/config`, `@/hooks`, `@/router`, `@/store`, `@/utils`)
5. Models/Enums (`@/models`, `@/enums`)
6. Type declarations (`type`)

#### Formatting (Prettier)
- 2-space indentation
- Single quotes for strings
- Semicolons required
- Print width: 120 characters

#### Styling (Less + Stylelint)
- Use `<style lang="less">`
- Properties ordered by stylelint-order
- Use Arco Design tokens: `var(--color-fill-1)` etc.
- Scoped styles preferred

#### Error Handling
- Use try/catch for async operations
- Display errors via Arco Message/Notification

---

### Backend (Java Spring Boot)

- Java 21 required
- Use Lombok (`@Data`, `@Service`, `@Controller`)
- Use `@RequiredArgsConstructor` for DI
- Use `@Transactional` for database operations
- MyBatis-Plus for data access
- Return `Result<T>` wrapper for REST responses

---

## Project Structure

### Frontend
```
frontend/src/
├── api/          # API modules
├── assets/       # Static assets
├── components/  # Vue components (pure/, business/)
├── config/      # App configuration
├── hooks/       # Composable hooks
├── models/      # TypeScript interfaces
├── router/      # Vue Router config
├── store/       # Pinia stores
├── utils/       # Utility functions
├── views/       # Page components
└── enums/       # TypeScript enums
```

### Backend
```
backend/
├── app/         # Main application code
├── framework/  # Framework utilities
├── services/   # Business services
└── pom.xml
```

---

## Linting

```bash
# ESLint
cd frontend
npx eslint . --ext .vue,.js,.ts,.tsx --fix

# Stylelint
npx stylelint 'src/**/*.{vue,less}' --fix
```

---

## Key Libraries

### Frontend
- **UI**: Arco Design Vue (`@arco-design/web-vue`)
- **State**: Pinia
- **HTTP**: Axios
- **i18n**: Vue I18n
- **Rich Text**: TipTap
- **Charts**: ECharts

### Backend
- Spring Boot 3.5.7
- MyBatis-Plus
- Redis (via Redisson)
- Quartz

---

## Tips for Agents

1. Run `pnpm type:check` before committing frontend changes
2. Run `pnpm lint` to fix style issues
3. Check import order - ESLint enforces ordering
4. Look at similar code for patterns
5. Avoid `any` - use proper types
6. Define component prop types
7. Use existing API module patterns
8. Use Pinia stores for shared state
