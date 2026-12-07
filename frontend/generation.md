# API Client Code Generation

The TypeScript API client is **generated automatically** from the backend's OpenAPI specification
using [Orval](https://orval.dev/). The generated files must **never be edited by hand** – any
manual changes will be overwritten the next time the generator runs.

---

## What gets generated

| Output path                                 | Contents                                                          |
|---------------------------------------------|-------------------------------------------------------------------|
| `src/api/generated/mitgliederverwaltung.ts` | React Query hooks (`useQuery` / `useMutation`) for every endpoint |
| `src/api/model/`                            | TypeScript interfaces and enums for all request/response types    |

---

## How to run the generator

```bash
npm run orval
```

> Re-run this command whenever the backend OpenAPI spec changes.

---

## Configuration – `orval.config.ts`

```ts
import {defineConfig} from 'orval';

export default defineConfig({
    myApi: {
        // Source: the backend OpenAPI spec
        input: '../backend/src/main/resources/openapi/clubmanagerApi.yaml',
        output: {
            mode: 'split',                    // one file per tag
            target: './src/api/generated',    // generated hooks
            schemas: './src/api/model',       // generated types
            client: 'react-query',            // use @tanstack/react-query
            override: {
                mutator: {
                    // every hook calls customAxios instead of plain fetch
                    path: './src/api/axiosInstance.ts',
                    name: 'customAxios',      // must match the export name!
                },
            },
        },
    },
});
```

### Key options explained

| Option         | Value                          | Meaning                                                                                |
|----------------|--------------------------------|----------------------------------------------------------------------------------------|
| `input`        | `../backend/.../rest-api.yaml` | Path to the OpenAPI spec that drives generation                                        |
| `mode`         | `split`                        | Generates one file per API tag instead of a single large file                          |
| `target`       | `src/api/generated`            | Output folder for the React Query hook files                                           |
| `schemas`      | `src/api/model`                | Output folder for TypeScript type files                                                |
| `client`       | `react-query`                  | Wraps every endpoint in a `useQuery` or `useMutation` hook                             |
| `mutator.name` | `customAxios`                  | Name of the function Orval calls – must exactly match the export in `axiosInstance.ts` |

---

## Custom Axios instance – `src/api/axiosInstance.ts`

All generated hooks route their HTTP calls through `customAxios`, which is a thin wrapper
around a shared Axios instance:

```ts
import axios from 'axios';

const axiosInstance = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL,  // set via .env file
    timeout: 10_000,
});

// Redirect to /login on 401
axiosInstance.interceptors.response.use(
    (response) => response,
    (error) => {
        if (error.response?.status === 401) {
            window.location.href = '/login';
        }
        return Promise.reject(error);
    }
);

// This export name must match `mutator.name` in orval.config.ts
export const customAxios = <T>(config: Parameters<typeof axiosInstance.request>[0]): Promise<T> => {
    return axiosInstance.request<T>(config).then((res) => res.data);
};
```

The `baseURL` is read from the `VITE_API_BASE_URL` environment variable.
See [`README.md`](./README.md) for details on how to configure it.

---

## Using a generated hook

```tsx
import {useGetMembers} from './api/generated/mitgliederverwaltung';

function MemberList() {
    const {data, isLoading} = useGetMembers();

    if (isLoading) return <p>Loading…</p>;
    return <ul>{data?.content.map(m => <li key={m.id}>{m.firstName} {m.lastName}</li>)}</ul>;
}
```

The hook is backed by React Query, so caching, refetching and error states are handled
automatically. The `QueryClientProvider` is set up in `src/main.tsx`.

---

## Important rules

- ❌ **Do not edit** any file inside `src/api/generated/` or `src/api/model/` manually.
- ✅ Always edit the **OpenAPI spec** in the backend and re-run `npm run orval`.
- ✅ If you need to change HTTP behaviour (headers, auth, error handling), edit `src/api/axiosInstance.ts`.
