"use client";

import { useState } from "react";
import { Button } from "primereact/button";
import { Dialog } from "primereact/dialog";
import { InputTextarea } from "primereact/inputtextarea";
import { profileApi } from "@/entities/profile/api";
import { formatApiError } from "@/shared/api/sandboxClient";
import { useAppToast } from "@/app/providers";

interface Props {
  visible: boolean;
  onHide: () => void;
  onImported: () => void;
}

export function ImportProfileDialog({ visible, onHide, onImported }: Props) {
  const toast = useAppToast();
  const [rawJson, setRawJson] = useState("");
  const [importing, setImporting] = useState(false);

  const handleFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const text = await file.text();
    setRawJson(text);
  };

  const handleImport = async () => {
    let payload: Record<string, unknown>;
    try {
      payload = JSON.parse(rawJson);
    } catch {
      toast.error("Please provide valid JSON");
      return;
    }
    setImporting(true);
    try {
      await profileApi.importProfile(payload);
      toast.success("Profile imported");
      setRawJson("");
      onImported();
      onHide();
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setImporting(false);
    }
  };

  return (
    <Dialog header="Import Profile Bundle" visible={visible} onHide={onHide} style={{ width: "min(620px, 95vw)" }} modal>
      <div className="flex flex-column gap-3">
        <div>
          <label className="block text-xs font-semibold text-700 mb-1">Upload Exported JSON File</label>
          <input type="file" accept=".json,application/json" onChange={handleFileChange} className="text-sm" />
        </div>
        <div>
          <label className="block text-xs font-semibold text-700 mb-1">Or Paste JSON</label>
          <InputTextarea
            value={rawJson}
            onChange={(e) => setRawJson(e.target.value)}
            rows={10}
            className="w-full mono text-xs"
            placeholder='{"profile": { ... }, "receivers": [], "templates": [], "rules": []}'
          />
        </div>
        <div className="flex justify-content-end gap-3 pt-2 border-top-1 surface-border">
          <Button label="Cancel" outlined onClick={onHide} />
          <Button label="Import" icon="pi pi-upload" loading={importing} disabled={!rawJson.trim()} onClick={handleImport} />
        </div>
      </div>
    </Dialog>
  );
}
