package coursework.petcaresystem.controllers;

import coursework.petcaresystem.hibernate.GenericHibernate;
import coursework.petcaresystem.model.*;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Desktop management of the same schedule and blocks used by Android availability. */
public final class ScheduleWindow {
    private final GenericHibernate db;
    private final User user;
    private final ComboBox<Employee> employees = new ComboBox<>();
    private final ListView<WorkSchedule> days = new ListView<>();
    private final ListView<ScheduleBlock> blocks = new ListView<>();
    private final Stage stage = new Stage();

    private static final List<String> WEEKDAYS = List.of(
            "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    );
    private static String dayName(int day) {
        return day >= 1 && day <= 7 ? WEEKDAYS.get(day - 1) : ("Day " + day);
    }

    public ScheduleWindow(GenericHibernate db, User user) { this.db=db; this.user=user; }
    public void show() {
        List<Employee> allowed = new ArrayList<>();
        if (user instanceof Administrator) allowed.addAll(db.readAll(Employee.class));
        if (user instanceof CompanyOwner owner && owner.getCompany() != null)
            allowed.addAll(db.findByIdParameter(Employee.class, "from Employee e where e.company.id = :id", owner.getCompany().getId()));
        allowed.sort(Comparator.comparing(Employee::getFirstName));
        employees.getItems().setAll(allowed);
        employees.setPromptText("Select employee"); employees.setMaxWidth(Double.MAX_VALUE);
        employees.valueProperty().addListener((o,a,b)->reload());
        if(!allowed.isEmpty())employees.setValue(allowed.get(0));
        days.setCellFactory(v -> new ListCell<>() {
            @Override protected void updateItem(WorkSchedule rule, boolean empty) {
                super.updateItem(rule,empty);
                if (empty || rule == null) { setText(null); return; }
                String datePrefix = rule.getWorkDate() != null ? (rule.getWorkDate() + " (") : "";
                String dateSuffix = rule.getWorkDate() != null ? ")" : "";
                setText(datePrefix + dayName(rule.getDayOfWeek()) + dateSuffix + " • " + rule.getStartTime() + "–" + rule.getEndTime() + " • capacity " + rule.getCapacity());
            }
        });
        blocks.setCellFactory(v -> new ListCell<>() {
            @Override protected void updateItem(ScheduleBlock rule, boolean empty) {
                super.updateItem(rule,empty);
                setText(empty||rule==null?null:rule.getStartAt()+" – "+rule.getEndAt()+" • "+rule.getReason());
            }
        });
        Button addDay=new Button("Add work hours"); addDay.setOnAction(e->workForm(null));
        Button editDay=new Button("Edit"); editDay.setOnAction(e->{if(days.getSelectionModel().getSelectedItem()!=null)workForm(days.getSelectionModel().getSelectedItem());});
        Button deleteDay=new Button("Delete"); deleteDay.setOnAction(e->{WorkSchedule s=days.getSelectionModel().getSelectedItem();if(s!=null)run(()->db.delete(WorkSchedule.class,s.getId()));});
        Button addBlock=new Button("Add break/holiday"); addBlock.setOnAction(e->blockForm(null));
        Button editBlock=new Button("Edit"); editBlock.setOnAction(e->{if(blocks.getSelectionModel().getSelectedItem()!=null)blockForm(blocks.getSelectionModel().getSelectedItem());});
        Button deleteBlock=new Button("Delete"); deleteBlock.setOnAction(e->{ScheduleBlock s=blocks.getSelectionModel().getSelectedItem();if(s!=null)run(()->db.delete(ScheduleBlock.class,s.getId()));});
        VBox dayPage=new VBox(8,days,new HBox(8,addDay,editDay,deleteDay));
        VBox blockPage=new VBox(8,blocks,new HBox(8,addBlock,editBlock,deleteBlock));
        TabPane tabs=new TabPane(new Tab("Work hours",dayPage),new Tab("Breaks / holidays",blockPage));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox root=new VBox(10,new Label("Employee"),employees,tabs);
        root.setPadding(new Insets(15)); VBox.setVgrow(tabs,javafx.scene.layout.Priority.ALWAYS);
        VBox.setVgrow(days,javafx.scene.layout.Priority.ALWAYS); VBox.setVgrow(blocks,javafx.scene.layout.Priority.ALWAYS);
        stage.setTitle("Employee schedule"); stage.setScene(new Scene(root,700,500));
        stage.initModality(Modality.APPLICATION_MODAL); reload(); stage.showAndWait();
    }
    private void reload() {
        Employee employee=employees.getValue();
        if(employee==null){days.getItems().clear();blocks.getItems().clear();return;}
        days.getItems().setAll(db.findByIdParameter(WorkSchedule.class, "from WorkSchedule s where s.employee.id = :id", employee.getId()));
        blocks.getItems().setAll(db.findByIdParameter(ScheduleBlock.class, "from ScheduleBlock s where s.employee.id = :id", employee.getId()));
    }
    private void run(Runnable action) {
        try { action.run(); reload(); }
        catch(RuntimeException error){new Alert(Alert.AlertType.ERROR,error.getMessage()).showAndWait();}
    }
    private void workForm(WorkSchedule current) {
        Employee employee=employees.getValue();if(employee==null)return;
        Dialog<ButtonType> dialog=new Dialog<>(); dialog.setTitle(current==null?"Add work hours":"Edit work hours");
        LocalDate initial = LocalDate.now();
        if (current != null) initial = current.getWorkDate() != null ? current.getWorkDate()
                : initial.with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.of(current.getDayOfWeek())));
        DatePicker datePicker = new DatePicker(initial);
        CheckBox weekly = new CheckBox("Repeat on this weekday every week");
        weekly.setSelected(current != null && current.getWorkDate() == null);
        TextField from=new TextField(current==null?"09:00":current.getStartTime().toString());
        TextField to=new TextField(current==null?"17:00":current.getEndTime().toString());
        TextField capacity=new TextField(current==null?"1":Integer.toString(current.getCapacity()));
        VBox fields=new VBox(8,new Label("Work date (calendar)"),datePicker,new Label("Start HH:mm"),from,
                new Label("End HH:mm (00:00 for midnight)"),to,new Label("Maximum animals at once"),capacity,weekly);
        dialog.getDialogPane().setContent(fields);dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);
        dialog.showAndWait().filter(ButtonType.OK::equals).ifPresent(result->run(()->{
            LocalDate pickedDate=datePicker.getValue();
            if(pickedDate==null)throw new IllegalArgumentException("Choose a date.");
            LocalTime start=LocalTime.parse(from.getText().trim()),end=LocalTime.parse(to.getText().trim());
            int count=Integer.parseInt(capacity.getText().trim());
            int dayNumber=pickedDate.getDayOfWeek().getValue();
            LocalDate workDate = weekly.isSelected() ? null : pickedDate;
            if((!end.equals(LocalTime.MIDNIGHT) && !start.isBefore(end))||count<1||count>100)throw new IllegalArgumentException("Check hours and capacity (1–100).");
            if(current==null)db.create(new WorkSchedule(db.nextId("WorkSchedule"),employee,dayNumber,workDate,start,end,count));
            else {current.setDayOfWeek(dayNumber);current.setWorkDate(workDate);current.setStartTime(start);current.setEndTime(end);current.setCapacity(count);db.update(current);}
        }));
    }
    private void blockForm(ScheduleBlock current) {
        Employee employee=employees.getValue();if(employee==null)return;
        Dialog<ButtonType> dialog=new Dialog<>();dialog.setTitle(current==null?"Add unavailable time":"Edit unavailable time");
        DatePicker startDate=new DatePicker(current==null?LocalDate.now():current.getStartAt().toLocalDate());
        DatePicker endDate=new DatePicker(current==null?LocalDate.now():current.getEndAt().toLocalDate());
        TextField startTime=new TextField(current==null?"12:00":current.getStartAt().toLocalTime().toString());
        TextField endTime=new TextField(current==null?"13:00":current.getEndAt().toLocalTime().toString());
        TextField reason=new TextField(current==null?"Break":current.getReason());
        VBox fields=new VBox(8,new Label("Start date"),startDate,new Label("Start HH:mm"),startTime,
                new Label("End date"),endDate,new Label("End HH:mm"),endTime,new Label("Reason"),reason);
        dialog.getDialogPane().setContent(fields);dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);
        dialog.showAndWait().filter(ButtonType.OK::equals).ifPresent(result->run(()->{
            LocalDateTime start=LocalDateTime.of(startDate.getValue(),LocalTime.parse(startTime.getText().trim()));
            LocalDateTime end=LocalDateTime.of(endDate.getValue(),LocalTime.parse(endTime.getText().trim()));
            String text=reason.getText().trim();
            if(!start.isBefore(end)||text.isBlank()||text.length()>80)throw new IllegalArgumentException("Check period and reason (1–80 characters).");
            if(current==null)db.create(new ScheduleBlock(db.nextId("ScheduleBlock"),employee,start,end,text));
            else {current.setStartAt(start);current.setEndAt(end);current.setReason(text);db.update(current);}
        }));
    }
}
