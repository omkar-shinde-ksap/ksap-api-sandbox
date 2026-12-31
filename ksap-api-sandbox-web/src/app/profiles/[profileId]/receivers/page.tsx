"use client";

import { useCallback, useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { Button } from "primereact/button";
import { Column } from "primereact/column";
import { confirmDialog } from "primereact/confirmdialog";
import { DataTable } from "primereact/datatable";
import { Dialog } from "primereact/dialog";
import { Dropdown } from "primereact/dropdown";
import { InputNumber } from "primereact/inputnumber";
import { InputSwitch } from "primereact/inputswitch";
import { InputText } from "primereact/inputtext";
import { InputTextarea } from "primereact/inputtextarea";
import { Sidebar } from "primereact/sidebar";
import { receiverApi } from "@/entities/receiver/api";
import { MODE_INFO, RECEIVER_MODES, Receiver, ReceiverMode } from "@/entities/receiver/types";
import { formatApiError } from "@/shared/api/sandboxClient";
import { HttpStatusBadge, MethodBadge, ModeBadge } from "@/shared/ui/StatusBadges";
import { useAppToast } from "@/app/providers";

const METHODS = ["GET", "POST", "PUT", "PATCH", "DELETE"];

export default function ReceiversPage() {
  const { profileId } = useParams<{ profileId: string }>();
  const toast = useAppToast();
  const [receivers, setReceivers] = useState<Receiver[]>([]);
  const [loading, setLoading] = useState(true);
  const [editing, setEditing] = useState<Receiver | null>(null);
  const [showCreate, setShowCreate] = useState(false);
  const [newCode, setNewCode] = useState("");
  const [newName, setNewName] = useState("");
  const [newMethod, setNewMethod] = useState("POST");
  const [newPath, setNewPath] = useState("/");
  const [newStatus, setNewStatus] = useState(200);
  const [newBody, setNewBody] = useState('{"status":"OK"}');
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      setReceivers(await receiverApi.list(profileId));
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setLoading(false);
    }
  }, [profileId, toast]);

  useEffect(() => {
    load();
  }, [load]);

  const handleCreate = async () => {
    if (!newCode.trim() || !newPath.trim()) {
      toast.error("Code and Path are required");
      return;
    }
    setSaving(true);
    try {
      await receiverApi.create({
        profileId,
        code: newCode.trim(),
        name: newName.trim() || newCode.trim(),
        enabled: true,
        isDefault: false,
        priority: 100,
        httpMethod: newMethod,
        pathPattern: newPath.trim(),
        requireToken: false,
        mode: "NORMAL",
        responseStatus: newStatus,
        responseBody: newBody,
        replayFirstResponse: true
      });
      toast.success("Receiver created");
      setShowCreate(false);
      setNewCode("");
      setNewName("");
      setNewPath("/");
      load();
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setSaving(false);
    }
  };

  const handleSaveEdit = async () => {
    if (!editing) return;
    setSaving(true);
    try {
      const payload: Receiver =
        editing.mode === "FAIL_N_THEN_OK"
          ? { ...editing, replayFirstResponse: false }
          : editing;
      const updated = await receiverApi.update(editing.id, payload);
      setReceivers((prev) => prev.map((r) => (r.id === updated.id ? updated : r)));
      setEditing(updated);
      toast.success("Receiver updated");
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setSaving(false);
    }
  };

  const handleQuickMode = async (mode: ReceiverMode) => {
    if (!editing) return;
    const modeMeta = MODE_INFO[mode];
    const nextStatus = mode === "DOWN" || mode === "FAIL_N_THEN_OK" || mode === "REJECT" || mode === "NO_ACK"
      ? (modeMeta.status ?? editing.responseStatus)
      : editing.responseStatus === 503 || editing.responseStatus === 400
        ? 200
        : editing.responseStatus;
    const nextReplay = mode === "FAIL_N_THEN_OK" ? false : editing.replayFirstResponse;

    try {
      if (nextReplay !== editing.replayFirstResponse || nextStatus !== editing.responseStatus) {
        await receiverApi.update(editing.id, {
          ...editing,
          mode,
          responseStatus: nextStatus,
          replayFirstResponse: nextReplay
        });
      }
      const updated = await receiverApi.updateMode(editing.id, {
        mode,
        slowDelayMs: editing.slowDelayMs,
        failCountTarget: editing.failCountTarget
      });
      setReceivers((prev) => prev.map((r) => (r.id === updated.id ? updated : r)));
      setEditing(updated);
      toast.info(
        mode === "FAIL_N_THEN_OK"
          ? `Mode set to ${mode} (status ${nextStatus}, replay turned off)`
          : `Mode set to ${mode} (status ${nextStatus})`
      );
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  const handleDelete = (rcv: Receiver) => {
    confirmDialog({
      message: `Delete receiver "${rcv.code}" (${rcv.httpMethod} ${rcv.pathPattern})?`,
      header: "Confirm Delete",
      acceptClassName: "p-button-danger",
      accept: async () => {
        try {
          await receiverApi.remove(rcv.id);
          setReceivers((prev) => prev.filter((r) => r.id !== rcv.id));
          if (editing?.id === rcv.id) setEditing(null);
          toast.success("Receiver deleted");
        } catch (err) {
          toast.error(formatApiError(err));
        }
      }
    });
  };

  const activeModeInfo = editing ? MODE_INFO[editing.mode] || MODE_INFO.NORMAL : null;

  return (
    <div>
      <div className="flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
        <div>
          <h1 className="text-xl font-bold text-900 m-0">Receivers</h1>
          <p className="text-sm text-600 mt-1 mb-0">Configure inbound endpoints, failure modes, and replay behavior.</p>
        </div>
        <Button label="New Receiver" icon="pi pi-plus" onClick={() => setShowCreate(true)} />
      </div>

      <div className="sandbox-card sandbox-table-wrap">
        <DataTable
          value={receivers}
          loading={loading}
          emptyMessage="No receivers configured yet."
          stripedRows
        >
          <Column header="Method" body={(r: Receiver) => <MethodBadge method={r.httpMethod} />} style={{ width: 95 }} />
          <Column field="pathPattern" header="Path" className="mono text-sm" />
          <Column field="code" header="Code" />
          <Column header="Mode" body={(r: Receiver) => <ModeBadge mode={r.mode} />} />
          <Column
            header="Replay"
            body={(r: Receiver) => (
              <span className="text-sm text-700">{r.replayFirstResponse ? "Yes" : "No"}</span>
            )}
          />
          <Column header="Status" body={(r: Receiver) => <HttpStatusBadge status={r.responseStatus} />} />
          <Column
            header="Actions"
            body={(r: Receiver) => (
              <div className="flex gap-3">
                <Button label="Edit" icon="pi pi-pencil" outlined size="small" onClick={() => setEditing(r)} />
                <Button icon="pi pi-trash" text severity="danger" size="small" onClick={() => handleDelete(r)} />
              </div>
            )}
          />
        </DataTable>
      </div>

      <Sidebar
        visible={Boolean(editing)}
        position="right"
        onHide={() => setEditing(null)}
        style={{ width: "min(540px, 95vw)" }}
        header={editing ? `Edit Receiver: ${editing.code}` : ""}
      >
        {editing && (
          <div className="flex flex-column gap-3 pb-4">
            <div>
              <label className="block text-xs font-semibold text-700 mb-2">Quick Mode Switch</label>
              <div className="flex flex-wrap gap-2">
                {RECEIVER_MODES.map((m) => (
                  <Button
                    key={m}
                    label={m}
                    size="small"
                    outlined={editing.mode !== m}
                    onClick={() => handleQuickMode(m)}
                  />
                ))}
              </div>
              {activeModeInfo && (
                <div className="text-xs text-500 mt-2">{activeModeInfo.note}</div>
              )}
            </div>

            <div className="grid">
              <div className="col-12 sm:col-4 min-w-0">
                <label className="block text-xs font-semibold text-700 mb-1">Method</label>
                <Dropdown
                  value={editing.httpMethod}
                  options={METHODS}
                  onChange={(e) => setEditing({ ...editing, httpMethod: e.value })}
                  className="w-full"
                />
              </div>
              <div className="col-12 sm:col-8 min-w-0">
                <label className="block text-xs font-semibold text-700 mb-1">Path</label>
                <InputText
                  value={editing.pathPattern}
                  onChange={(e) => setEditing({ ...editing, pathPattern: e.target.value })}
                  className="w-full mono text-sm"
                />
              </div>
            </div>

            <div className="grid">
              <div className="col-12 sm:col-4 min-w-0">
                <label className="block text-xs font-semibold text-700 mb-1">Status</label>
                <InputNumber
                  value={editing.responseStatus}
                  min={200}
                  max={599}
                  useGrouping={false}
                  onValueChange={(e) => setEditing({ ...editing, responseStatus: e.value ?? 200 })}
                  className="w-full"
                  inputClassName="w-full"
                />
              </div>
              <div className="col-12 sm:col-4 min-w-0">
                <label className="block text-xs font-semibold text-700 mb-1">Slow (ms)</label>
                <InputNumber
                  value={editing.slowDelayMs}
                  min={0}
                  useGrouping={false}
                  onValueChange={(e) => setEditing({ ...editing, slowDelayMs: e.value ?? 0 })}
                  className="w-full"
                  inputClassName="w-full"
                />
              </div>
              <div className="col-12 sm:col-4 min-w-0">
                <label className="block text-xs font-semibold text-700 mb-1">Fail Count</label>
                <InputNumber
                  value={editing.failCountTarget}
                  min={0}
                  useGrouping={false}
                  onValueChange={(e) => setEditing({ ...editing, failCountTarget: e.value ?? 0 })}
                  className="w-full"
                  inputClassName="w-full"
                />
              </div>
            </div>

            <div className="flex align-items-center justify-content-between gap-3">
              <div>
                <div className="text-sm font-medium text-700">Replay First Response</div>
                {editing.mode === "FAIL_N_THEN_OK" && (
                  <div className="text-xs text-500">Disabled while mode is FAIL_N_THEN_OK.</div>
                )}
              </div>
              <InputSwitch
                checked={editing.mode === "FAIL_N_THEN_OK" ? false : editing.replayFirstResponse}
                disabled={editing.mode === "FAIL_N_THEN_OK"}
                onChange={(e) => setEditing({ ...editing, replayFirstResponse: Boolean(e.value) })}
              />
            </div>

            <div className="flex align-items-center justify-content-between gap-3">
              <span className="text-sm font-medium text-700">Require OAuth Token</span>
              <InputSwitch
                checked={editing.requireToken}
                onChange={(e) => setEditing({ ...editing, requireToken: Boolean(e.value) })}
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-700 mb-1">Response Body</label>
              <InputTextarea
                value={editing.responseBody || ""}
                onChange={(e) => setEditing({ ...editing, responseBody: e.target.value })}
                rows={6}
                className="w-full mono text-xs"
              />
            </div>

            <div className="flex justify-content-end gap-3 pt-2 border-top-1 surface-border">
              <Button label="Close" outlined onClick={() => setEditing(null)} />
              <Button label="Save Changes" icon="pi pi-check" loading={saving} onClick={handleSaveEdit} />
            </div>
          </div>
        )}
      </Sidebar>

      <Dialog header="New Receiver" visible={showCreate} onHide={() => setShowCreate(false)} style={{ width: "min(520px, 95vw)" }} modal>
        <div className="flex flex-column gap-3">
          <div className="grid">
            <div className="col-12 sm:col-6 min-w-0">
              <label className="block text-xs font-semibold text-700 mb-1">Code *</label>
              <InputText value={newCode} onChange={(e) => setNewCode(e.target.value)} className="w-full" />
            </div>
            <div className="col-12 sm:col-6 min-w-0">
              <label className="block text-xs font-semibold text-700 mb-1">Name</label>
              <InputText value={newName} onChange={(e) => setNewName(e.target.value)} className="w-full" />
            </div>
          </div>
          <div className="grid">
            <div className="col-12 sm:col-4 min-w-0">
              <label className="block text-xs font-semibold text-700 mb-1">Method</label>
              <Dropdown value={newMethod} options={METHODS} onChange={(e) => setNewMethod(e.value)} className="w-full" />
            </div>
            <div className="col-12 sm:col-8 min-w-0">
              <label className="block text-xs font-semibold text-700 mb-1">Path *</label>
              <InputText value={newPath} onChange={(e) => setNewPath(e.target.value)} className="w-full mono text-sm" />
            </div>
          </div>
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Response Status</label>
            <InputNumber
              value={newStatus}
              min={200}
              max={599}
              useGrouping={false}
              onValueChange={(e) => setNewStatus(e.value ?? 200)}
              className="w-full"
              inputClassName="w-full"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Response Body</label>
            <InputTextarea value={newBody} onChange={(e) => setNewBody(e.target.value)} rows={4} className="w-full mono text-xs" />
          </div>
          <div className="flex justify-content-end gap-3 pt-2 border-top-1 surface-border">
            <Button label="Cancel" outlined onClick={() => setShowCreate(false)} />
            <Button label="Create Receiver" icon="pi pi-check" loading={saving} onClick={handleCreate} />
          </div>
        </div>
      </Dialog>
    </div>
  );
}
