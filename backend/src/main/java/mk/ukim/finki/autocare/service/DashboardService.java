package mk.ukim.finki.autocare.service;

import mk.ukim.finki.autocare.model.dto.DashboardResponse;

/** The admin's landing page. It only reads work orders; they are changed through {@link WorkOrderService}. */
public interface DashboardService {

    /** The dashboard as it is now. "Today" goes by the shop's clock. */
    DashboardResponse getDashboard();
}
