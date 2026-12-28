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
import { TabPanel, TabView } from "primereact/tabview";
import { scenarioApi } from "@/entities/scenario/api";
import {
  SCENARIO_STEP_TYPES,
  Scenario,
  ScenarioRun,
  ScenarioRunDetail,
  ScenarioRunStep,
  ScenarioStep,
  ScenarioStepType,
  STEP_DEFAULT_CONFIGS
} from "@/entities/scenario/types";
import { formatApiError } from "@/shared/api/sandboxClient";
import { prettyJson } from "@/shared/ui/StatusBadges";
import { useAppToast } from "@/app/providers";

function RunStatusBadge({ status }: { status: string }) {
  const s = (status || "").toUpperCase();
  const cls =
    s === "PASSED" || s === "COMPLETED" || s === "OK"
      ? "badge-green"
      : s === "RUNNING" || s === "PENDING"
        ? "badge-blue"
        : s === "WAITING_MANUAL" || s === "STOP_REQUESTED"
          ? "badge-amber"
          : s === "FAILED" || s === "ERROR" || s === "STOPPED"
            ? "badge-red"
            : "badge-gray";
  return <span className={`sandbox-badge ${cls}`}>{s || "UNKNOWN"}</span>;
}

function StepTypeBadge({ stepType }: { stepType: string }) {
  const t = (stepType || "").toUpperCase();
  const cls =
    t === "SEND"
      ? "badge-green"
      : t === "WAIT_FOR_RECEIVE" || t === "POLL_UNTIL"
        ? "badge-blue"
        : t === "ASSERT"
          ? "badge-purple"
          : t === "SET_MODE" || t === "DELAY"
            ? "badge-amber"
            : t === "EXPECT_NO_RECEIVE"
              ? "badge-red"
              : "badge-gray";
  return <span className={`sandbox-badge ${cls}`}>{t}</span>;
}

export default function ScenariosPage() {
  const { profileId } = useParams<{ profileId: string }>();
  const toast = useAppToast();

  const [scenarios, setScenarios] = useState<Scenario[]>([]);
  const [selected, setSelected] = useState<Scenario | null>(null);
  const [steps, setSteps] = useState<ScenarioStep[]>([]);
  const [runs, setRuns] = useState<ScenarioRun[]>([]);
  const [loading, setLoading] = useState(true);
  const [detailLoading, setDetailLoading] = useState(false);

  const [showCreate, setShowCreate] = useState(false);
  const [newCode, setNewCode] = useState("");
  const [newName, setNewName] = useState("");
  const [creating, setCreating] = useState(false);

  const [showAddStep, setShowAddStep] = useState(false);
  const [stepSeq, setStepSeq] = useState<number>(1);
  const [stepType, setStepType] = useState<ScenarioStepType>("SEND");
  const [stepName, setStepName] = useState("");
  const [stepConfig, setStepConfig] = useState(STEP_DEFAULT_CONFIGS.SEND);
  const [stepContinue, setStepContinue] = useState(false);
  const [addingStep, setAddingStep] = useState(false);

  const [showRunDialog, setShowRunDialog] = useState(false);
  const [runVarsText, setRunVarsText] = useState("{}");
  const [startingRun, setStartingRun] = useState(false);

  const [activeRunDetail, setActiveRunDetail] = useState<ScenarioRunDetail | null>(null);

  const loadScenarios = useCallback(async () => {
    setLoading(true);
    try {
      const list = await scenarioApi.list(profileId);
      setScenarios(list);
      setSelected((prev) => {
        if (prev) {
          const found = list.find((s) => s.id === prev.id);
          if (found) return found;
        }
        return list[0] || null;
      });
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setLoading(false);
    }
  }, [profileId, toast]);

  const loadScenarioDetail = useCallback(
    async (scenarioId: string) => {
      setDetailLoading(true);
      try {
        const [st, rn] = await Promise.all([
          scenarioApi.listSteps(scenarioId),
          scenarioApi.listRuns(scenarioId)
        ]);
        setSteps(st);
        setRuns(rn);
      } catch (err) {
        toast.error(formatApiError(err));
      } finally {
        setDetailLoading(false);
      }
    },
    [toast]
  );

  useEffect(() => {
    loadScenarios();
  }, [loadScenarios]);

  useEffect(() => {
    if (selected) {
      loadScenarioDetail(selected.id);
    } else {
      setSteps([]);
      setRuns([]);
    }
  }, [selected, loadScenarioDetail]);

  const openRunDetail = useCallback(
    async (runId: string) => {
      try {
        setActiveRunDetail(await scenarioApi.getRunDetail(runId));
      } catch (err) {
        toast.error(formatApiError(err));
      }
    },
    [toast]
  );

  useEffect(() => {
    if (!activeRunDetail) return;
    const status = activeRunDetail.run.status.toUpperCase();
    if (status !== "RUNNING" && status !== "PENDING" && status !== "WAITING_MANUAL") return;
    const timer = window.setInterval(async () => {
      try {
        const updated = await scenarioApi.getRunDetail(activeRunDetail.run.id);
        setActiveRunDetail(updated);
        if (selected) {
          setRuns(await scenarioApi.listRuns(selected.id));
        }
      } catch {
        return;
      }
    }, 2000);
    return () => window.clearInterval(timer);
  }, [activeRunDetail, selected]);

  const handleCreate = async () => {
    if (!newCode.trim() || !newName.trim()) {
      toast.error("Scenario code and name are required.");
      return;
    }
    setCreating(true);
    try {
      const created = await scenarioApi.create({
        profileId,
        code: newCode.trim(),
        name: newName.trim()
      });
      toast.success("Scenario created.");
      setShowCreate(false);
      setNewCode("");
      setNewName("");
      await loadScenarios();
      setSelected(created);
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setCreating(false);
    }
  };

  const handleDeleteScenario = (sc: Scenario) => {
    confirmDialog({
      message: `Delete scenario "${sc.name}" and its steps/runs?`,
      header: "Delete Scenario",
      icon: "pi pi-exclamation-triangle",
      acceptClassName: "p-button-danger",
      accept: async () => {
        try {
          await scenarioApi.remove(sc.id);
          toast.success("Scenario deleted.");
          if (selected?.id === sc.id) setSelected(null);
          await loadScenarios();
        } catch (err) {
          toast.error(formatApiError(err));
        }
      }
    });
  };

  const openAddStep = () => {
    const nextSeq = steps.length > 0 ? Math.max(...steps.map((s) => s.seq)) + 1 : 1;
    setStepSeq(nextSeq);
    setStepType("SEND");
    setStepName("");
    setStepConfig(STEP_DEFAULT_CONFIGS.SEND);
    setStepContinue(false);
    setShowAddStep(true);
  };

  const handleAddStep = async () => {
    if (!selected) return;
    if (!stepName.trim()) {
      toast.error("Step name is required.");
      return;
    }
    if (stepConfig.trim()) {
      try {
        JSON.parse(stepConfig);
      } catch {
        toast.error("Config JSON must be valid JSON.");
        return;
      }
    }
    setAddingStep(true);
    try {
      await scenarioApi.addStep(selected.id, {
        seq: stepSeq,
        stepType,
        name: stepName.trim(),
        configJson: stepConfig.trim() || null,
        continueOnFailure: stepContinue
      });
      toast.success("Step added.");
      setShowAddStep(false);
      await loadScenarioDetail(selected.id);
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setAddingStep(false);
    }
  };

  const handleDeleteStep = (step: ScenarioStep) => {
    if (!selected) return;
    confirmDialog({
      message: `Delete step "${step.name}"?`,
      header: "Delete Step",
      icon: "pi pi-exclamation-triangle",
      acceptClassName: "p-button-danger",
      accept: async () => {
        try {
          await scenarioApi.deleteStep(selected.id, step.id);
          toast.success("Step deleted.");
          await loadScenarioDetail(selected.id);
        } catch (err) {
          toast.error(formatApiError(err));
        }
      }
    });
  };

  const handleStartRun = async () => {
    if (!selected) return;
    let parsedVars: Record<string, string> = {};
    if (runVarsText.trim()) {
      try {
        parsedVars = JSON.parse(runVarsText) as Record<string, string>;
      } catch {
        toast.error("Run variables must be valid JSON.");
        return;
      }
    }
    setStartingRun(true);
    try {
      const run = await scenarioApi.startRun(selected.id, parsedVars);
      toast.success("Scenario run started.");
      setShowRunDialog(false);
      await loadScenarioDetail(selected.id);
      await openRunDetail(run.id);
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setStartingRun(false);
    }
  };

  const handleStopRun = async (runId: string) => {
    try {
      await scenarioApi.stopRun(runId);
      toast.info("Stop requested.");
      await openRunDetail(runId);
      if (selected) setRuns(await scenarioApi.listRuns(selected.id));
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  const handleManual = async (runId: string, proceed: boolean) => {
    try {
      await scenarioApi.completeManual(runId, proceed);
      toast.success(proceed ? "Manual step continued." : "Manual step marked failed.");
      await openRunDetail(runId);
      if (selected) setRuns(await scenarioApi.listRuns(selected.id));
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  const stepNameById = new Map(steps.map((s) => [s.id, `${s.seq}. ${s.name}`]));

  return (
    <div>
      <div className="flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
        <div>
          <h1 className="text-xl font-bold text-900 m-0">Scenarios</h1>
          <p className="text-sm text-600 mt-1 mb-0">
            Chain outbound sends, receiver waits, assertions, delays, mode switches, and manual checks.
          </p>
        </div>
        <Button label="New Scenario" icon="pi pi-plus" onClick={() => setShowCreate(true)} />
      </div>

      <div className="grid">
        <div className="col-12 lg:col-4">
          <div className="sandbox-card sandbox-table-wrap">
            <div className="p-3 border-bottom-1 surface-border flex justify-content-between align-items-center">
              <span className="font-semibold text-sm text-900">Scenarios ({scenarios.length})</span>
              <Button icon="pi pi-refresh" text size="small" onClick={loadScenarios} loading={loading} />
            </div>
            {scenarios.length === 0 ? (
              <div className="p-4 text-center text-sm text-500">No scenarios configured yet.</div>
            ) : (
              <div>
                {scenarios.map((sc) => (
                  <div
                    key={sc.id}
                    className={`sandbox-list-row ${selected?.id === sc.id ? "active" : ""}`}
                    onClick={() => setSelected(sc)}
                  >
                    <div className="min-w-0">
                      <div className="font-semibold text-sm text-900">{sc.name}</div>
                      <div className="mono text-xs text-500">{sc.code}</div>
                    </div>
                    <Button
                      icon="pi pi-trash"
                      text
                      severity="danger"
                      size="small"
                      onClick={(e) => {
                        e.stopPropagation();
                        handleDeleteScenario(sc);
                      }}
                    />
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        <div className="col-12 lg:col-8">
          {!selected ? (
            <div className="sandbox-card p-6 text-center text-500">
              Select a scenario on the left or create a new one.
            </div>
          ) : (
            <div className="sandbox-card p-4">
              <div className="flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
                <div>
                  <h2 className="text-lg font-bold text-900 m-0">{selected.name}</h2>
                  <div className="mono text-xs text-500">{selected.code}</div>
                </div>
                <div className="flex gap-3">
                  <Button
                    label="Refresh"
                    icon="pi pi-refresh"
                    outlined
                    size="small"
                    loading={detailLoading}
                    onClick={() => loadScenarioDetail(selected.id)}
                  />
                  <Button
                    label="Add Step"
                    icon="pi pi-plus"
                    outlined
                    size="small"
                    onClick={openAddStep}
                  />
                  <Button
                    label="Run Scenario"
                    icon="pi pi-play"
                    size="small"
                    onClick={() => {
                      setRunVarsText("{}");
                      setShowRunDialog(true);
                    }}
                  />
                </div>
              </div>

              <TabView>
                <TabPanel header={`Steps (${steps.length})`}>
                  <DataTable
                    value={steps}
                    loading={detailLoading}
                    emptyMessage="No steps added yet. Click Add Step to build this scenario."
                    stripedRows
                  >
                    <Column field="seq" header="#" style={{ width: 60 }} />
                    <Column header="Type" body={(s: ScenarioStep) => <StepTypeBadge stepType={s.stepType} />} style={{ width: 170 }} />
                    <Column field="name" header="Step Name" />
                    <Column
                      header="On Failure"
                      body={(s: ScenarioStep) => (
                        <span className="text-sm text-700">{s.continueOnFailure ? "Continue" : "Stop"}</span>
                      )}
                      style={{ width: 110 }}
                    />
                    <Column
                      header="Actions"
                      body={(s: ScenarioStep) => (
                        <Button
                          icon="pi pi-trash"
                          text
                          severity="danger"
                          size="small"
                          onClick={() => handleDeleteStep(s)}
                        />
                      )}
                      style={{ width: 80 }}
                    />
                  </DataTable>
                </TabPanel>

                <TabPanel header={`Runs (${runs.length})`}>
                  <DataTable
                    value={runs}
                    loading={detailLoading}
                    emptyMessage="No runs yet. Click Run Scenario to execute."
                    stripedRows
                  >
                    <Column header="Status" body={(r: ScenarioRun) => <RunStatusBadge status={r.status} />} style={{ width: 150 }} />
                    <Column field="startedAt" header="Started At" className="text-xs" />
                    <Column field="finishedAt" header="Finished At" className="text-xs" />
                    <Column field="errorMessage" header="Error" className="text-xs" />
                    <Column
                      header="Actions"
                      body={(r: ScenarioRun) => (
                        <div className="flex gap-3">
                          <Button
                            label="View"
                            icon="pi pi-eye"
                            outlined
                            size="small"
                            onClick={() => openRunDetail(r.id)}
                          />
                        </div>
                      )}
                      style={{ width: 110 }}
                    />
                  </DataTable>
                </TabPanel>
              </TabView>
            </div>
          )}
        </div>
      </div>

      <Dialog
        header="New Scenario"
        visible={showCreate}
        onHide={() => setShowCreate(false)}
        style={{ width: "min(460px, 95vw)" }}
      >
        <div className="flex flex-column gap-3">
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Code</label>
            <InputText value={newCode} onChange={(e) => setNewCode(e.target.value)} className="w-full mono" placeholder="e.g. checkin-flow" />
          </div>
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Name</label>
            <InputText value={newName} onChange={(e) => setNewName(e.target.value)} className="w-full" placeholder="e.g. Check-in Auto Status" />
          </div>
          <div className="flex justify-content-end gap-3 mt-2">
            <Button label="Cancel" outlined severity="secondary" onClick={() => setShowCreate(false)} />
            <Button label="Create" icon="pi pi-check" loading={creating} onClick={handleCreate} />
          </div>
        </div>
      </Dialog>

      <Dialog
        header="Add Scenario Step"
        visible={showAddStep}
        onHide={() => setShowAddStep(false)}
        style={{ width: "min(560px, 95vw)" }}
      >
        <div className="flex flex-column gap-3">
          <div className="grid">
            <div className="col-4">
              <label className="block text-xs font-semibold text-700 mb-1">Sequence</label>
              <InputNumber value={stepSeq} onValueChange={(e) => setStepSeq(e.value ?? 1)} className="w-full" min={1} />
            </div>
            <div className="col-8">
              <label className="block text-xs font-semibold text-700 mb-1">Step Type</label>
              <Dropdown
                value={stepType}
                options={SCENARIO_STEP_TYPES}
                onChange={(e) => {
                  const next = e.value as ScenarioStepType;
                  setStepType(next);
                  setStepConfig(STEP_DEFAULT_CONFIGS[next]);
                }}
                className="w-full"
              />
            </div>
          </div>
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Step Name</label>
            <InputText value={stepName} onChange={(e) => setStepName(e.target.value)} className="w-full" placeholder="e.g. Send Shipment Status" />
          </div>
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Config JSON</label>
            <InputTextarea
              value={stepConfig}
              onChange={(e) => setStepConfig(e.target.value)}
              rows={7}
              className="w-full mono text-xs"
            />
          </div>
          <div className="flex align-items-center gap-3">
            <InputSwitch checked={stepContinue} onChange={(e) => setStepContinue(Boolean(e.value))} />
            <span className="text-sm text-700">Continue on failure</span>
          </div>
          <div className="flex justify-content-end gap-3 mt-2">
            <Button label="Cancel" outlined severity="secondary" onClick={() => setShowAddStep(false)} />
            <Button label="Add Step" icon="pi pi-plus" loading={addingStep} onClick={handleAddStep} />
          </div>
        </div>
      </Dialog>

      <Dialog
        header={selected ? `Run Scenario: ${selected.name}` : "Run Scenario"}
        visible={showRunDialog}
        onHide={() => setShowRunDialog(false)}
        style={{ width: "min(480px, 95vw)" }}
      >
        <div className="flex flex-column gap-3">
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Initial Run Variables (JSON)</label>
            <InputTextarea
              value={runVarsText}
              onChange={(e) => setRunVarsText(e.target.value)}
              rows={5}
              className="w-full mono text-xs"
            />
          </div>
          <div className="flex justify-content-end gap-3">
            <Button label="Cancel" outlined severity="secondary" onClick={() => setShowRunDialog(false)} />
            <Button label="Start Run" icon="pi pi-play" loading={startingRun} onClick={handleStartRun} />
          </div>
        </div>
      </Dialog>

      <Sidebar
        visible={Boolean(activeRunDetail)}
        position="right"
        onHide={() => setActiveRunDetail(null)}
        style={{ width: "min(560px, 95vw)" }}
        header="Scenario Run Detail"
      >
        {activeRunDetail && (
          <div className="flex flex-column gap-3">
            <div className="flex flex-wrap align-items-center justify-content-between gap-2">
              <RunStatusBadge status={activeRunDetail.run.status} />
              <div className="flex gap-3">
                {(activeRunDetail.run.status === "RUNNING" || activeRunDetail.run.status === "PENDING") && (
                  <Button
                    label="Stop Run"
                    icon="pi pi-stop"
                    severity="danger"
                    outlined
                    size="small"
                    onClick={() => handleStopRun(activeRunDetail.run.id)}
                  />
                )}
                {activeRunDetail.run.status === "WAITING_MANUAL" && (
                  <>
                    <Button
                      label="Fail"
                      icon="pi pi-times"
                      severity="danger"
                      outlined
                      size="small"
                      onClick={() => handleManual(activeRunDetail.run.id, false)}
                    />
                    <Button
                      label="Continue"
                      icon="pi pi-check"
                      size="small"
                      onClick={() => handleManual(activeRunDetail.run.id, true)}
                    />
                  </>
                )}
              </div>
            </div>

            <div className="text-xs text-500">
              <div>Started: {activeRunDetail.run.startedAt}</div>
              <div>Finished: {activeRunDetail.run.finishedAt || "-"}</div>
            </div>

            {activeRunDetail.run.errorMessage && (
              <pre className="sandbox-code-block mono">{activeRunDetail.run.errorMessage}</pre>
            )}

            <div className="font-semibold text-sm text-900">Step Results</div>
            {activeRunDetail.steps.length === 0 ? (
              <div className="text-sm text-500">Waiting for step results...</div>
            ) : (
              <div className="flex flex-column gap-2">
                {activeRunDetail.steps.map((rs: ScenarioRunStep) => (
                  <div key={rs.id} className="sandbox-profile-chip">
                    <div className="flex justify-content-between align-items-center gap-2 mb-1">
                      <span className="font-semibold text-sm text-900">
                        {stepNameById.get(rs.stepId) || rs.stepId}
                      </span>
                      <div className="flex align-items-center gap-3">
                        <span className="text-xs text-500">{rs.durationMs} ms</span>
                        <RunStatusBadge status={rs.status} />
                      </div>
                    </div>
                    {rs.message && <div className="text-xs text-600">{rs.message}</div>}
                    {rs.exchangeIds && (
                      <div className="mono text-xs text-500 mt-1">Exchanges: {rs.exchangeIds}</div>
                    )}
                  </div>
                ))}
              </div>
            )}

            {activeRunDetail.run.runVariables && (
              <div>
                <div className="font-semibold text-sm text-900 mb-1">Run Variables</div>
                <pre className="sandbox-code-block mono">{prettyJson(activeRunDetail.run.runVariables)}</pre>
              </div>
            )}
          </div>
        )}
      </Sidebar>
    </div>
  );
}
