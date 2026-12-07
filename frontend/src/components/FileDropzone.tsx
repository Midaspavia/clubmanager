import {useState, type DragEvent, type RefObject} from "react";
import UploadFile from "@mui/icons-material/UploadFile";
import {Box, Typography} from "@mui/material";

type FileDropzoneProps = {
    fileInputRef: RefObject<HTMLInputElement | null>;
    onFileDrop: (file: File | undefined) => Promise<boolean> | boolean;
    maintext: string;
    subtext: string;
};

function handleDragOver(event: DragEvent<HTMLButtonElement>) {
    event.preventDefault();
    event.dataTransfer.dropEffect = "copy";
}

export function FileDropzone({
    fileInputRef,
    onFileDrop,
    maintext,
    subtext,
}: FileDropzoneProps) {
    const [isDragActive, setIsDragActive] = useState(false);

    function openFilePicker() {
        fileInputRef.current?.click();
    }

    function handleDragEnter(event: DragEvent<HTMLButtonElement>) {
        event.preventDefault();
        setIsDragActive(true);
    }

    function handleDragLeave(event: DragEvent<HTMLButtonElement>) {
        event.preventDefault();
        if (event.currentTarget.contains(event.relatedTarget as Node | null)) {
            return;
        }
        setIsDragActive(false);
    }

    async function handleDrop(event: DragEvent<HTMLButtonElement>) {
        event.preventDefault();
        setIsDragActive(false);

        const droppedFile = event.dataTransfer.files?.[0];
        await onFileDrop(droppedFile);
    }

    return (
        <Box
            component="button"
            type="button"
            aria-label="Datei per Drag-and-drop hinzufügen"
            onClick={openFilePicker}
            onDragOver={handleDragOver}
            onDragEnter={handleDragEnter}
            onDragLeave={handleDragLeave}
            onDrop={handleDrop}
            sx={{
                mt: 3,
                p: 3,
                width: "100%",
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                borderRadius: 2,
                border: "2px dashed",
                borderColor: isDragActive ? "primary.main" : "divider",
                bgcolor: isDragActive ? "primary.main" : "background.paper",
                cursor: "pointer",
                transition: "all 0.2s",
                background: isDragActive ? "rgba(46, 46, 77, 0.05)" : undefined,
                textAlign: "center",
                "&:hover": {
                    borderColor: "primary.main",
                    bgcolor: "primary.main",
                    background: "rgba(46, 46, 77, 0.05)",
                },
            }}
        >
            <UploadFile sx={{fontSize: 24, marginBottom: 1.5, opacity: 0.6}}/>
            <Typography variant="body2" sx={{fontWeight: 500}}>
                {maintext}
            </Typography>
            <Typography variant="caption" sx={{ mt: 0.5, color: "text.secondary" }}>
                {subtext}
            </Typography>
        </Box>
    );
}
