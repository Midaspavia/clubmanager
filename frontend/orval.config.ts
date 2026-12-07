import { defineConfig } from 'orval';

export default defineConfig({
    myApi: {
        input: '../backend/src/main/resources/openapi/clubmanagerApi.yaml',
        output: {
            mode: 'split',
            target: './src/api/generated',
            schemas: './src/api/model',
            client: 'react-query',
            override: {
                mutator: {
                    path: './src/api/axiosInstance.ts',
                    name: 'customAxios',
                },
            },
        },
    },
});
