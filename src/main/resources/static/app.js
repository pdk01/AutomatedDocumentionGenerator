const form = document.getElementById("doc-form");
const statusView = document.getElementById("status-view");
const formError = document.getElementById("form-error");
const archiveInput = document.getElementById("archive");
const dropzone = document.querySelector(".dropzone");

let pollInterval = null;

dropzone.addEventListener("dragover", (event) => {
  event.preventDefault();
  dropzone.classList.add("hover");
});

dropzone.addEventListener("dragleave", () => {
  dropzone.classList.remove("hover");
});

dropzone.addEventListener("drop", (event) => {
  event.preventDefault();
  dropzone.classList.remove("hover");
  if (event.dataTransfer.files.length) {
    archiveInput.files = event.dataTransfer.files;
  }
});

form.addEventListener("submit", async (event) => {
  event.preventDefault();
  formError.textContent = "";

  const githubUrl = document.getElementById("githubUrl").value.trim();
  const projectName = document.getElementById("projectName").value.trim();
  const includeLlm = document.getElementById("includeLlm").checked;
  const includeDiagrams = document.getElementById("includeDiagrams").checked;
  const email = document.getElementById("email").value.trim();
  const archive = archiveInput.files[0];

  if (!githubUrl && !archive) {
    formError.textContent = "Provide a GitHub URL or upload a ZIP.";
    return;
  }

  const formData = new FormData();
  if (githubUrl) formData.append("githubUrl", githubUrl);
  if (projectName) formData.append("projectName", projectName);
  formData.append("includeLlm", includeLlm);
  formData.append("includeDiagrams", includeDiagrams);
  if (email) formData.append("email", email);
  if (archive) formData.append("archive", archive);

  renderStatus({
    status: "QUEUED",
    message: "Submitting job...",
    jobId: null,
  });

  try {
    const response = await fetch("/api/docs/analyze", {
      method: "POST",
      body: formData,
    });

    if (!response.ok) {
      throw new Error("Failed to submit job.");
    }

    const job = await response.json();
    renderStatus({
      status: job.status,
      message: job.message || "Job queued.",
      jobId: job.id,
    });

    startPolling(job.id);
  } catch (error) {
    renderError(error.message);
  }
});

function renderStatus({ status, message, jobId, downloadUrl }) {
  statusView.innerHTML = `
    <div class="status-pill">${status}</div>
    <div>${message || ""}</div>
    ${jobId ? `<div class="muted">Job ID: ${jobId}</div>` : ""}
    <div class="status-actions">
      ${downloadUrl ? `<a href="${downloadUrl}">Download ZIP</a>` : ""}
    </div>
  `;
}

function renderError(message) {
  statusView.innerHTML = `
    <div class="status-pill" style="background: rgba(255, 123, 123, 0.12); color: #ff7b7b;">ERROR</div>
    <div>${message}</div>
  `;
}

function startPolling(jobId) {
  if (pollInterval) clearInterval(pollInterval);

  pollInterval = setInterval(async () => {
    try {
      const response = await fetch(`/api/docs/jobs/${jobId}`);
      if (!response.ok) {
        throw new Error("Failed to fetch job status.");
      }
      const job = await response.json();

      const downloadUrl =
        job.status === "COMPLETED" ? `/api/docs/jobs/${jobId}/download` : null;

      renderStatus({
        status: job.status,
        message: job.message,
        jobId: job.id,
        downloadUrl,
      });

      if (job.status === "COMPLETED" || job.status === "FAILED") {
        clearInterval(pollInterval);
      }
    } catch (error) {
      renderError(error.message);
      clearInterval(pollInterval);
    }
  }, 2000);
}
