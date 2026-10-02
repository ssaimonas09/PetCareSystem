package coursework.petcaresystem.controllers;

import coursework.petcaresystem.model.Company;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import javafx.stage.Stage;

import java.net.URL;
import java.util.ResourceBundle;

public class CompanyFormController implements Initializable {

    @FXML
    private TextField companyNameField;

    @FXML
    private TextField companyCityField;

    @FXML
    private TextField companyAddressField;

    @FXML
    private TextArea companyDescriptionArea;

    @FXML
    private CheckBox companyActiveCheckBox;

    @FXML
    private Button companySaveButton;

    @FXML
    private Button companyCancelButton;

    private Company company;
    private int companyId;

    public void setCompanyId(int companyId) {
        this.companyId = companyId;
    }

    public Company getCompany() {
        return company;
    }

    public void setCompanyToEdit(Company company) {

        this.companyId = company.getId();

        companyNameField.setText(company.getName());
        companyCityField.setText(company.getCity());
        companyAddressField.setText(company.getAddress());
        companyDescriptionArea.setText(company.getDescription());
        companyActiveCheckBox.setSelected(company.isActive());
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {

    }

    @FXML
    private void handleSave() {

        if (companyNameField.getText().isBlank()
                || companyCityField.getText().isBlank()
                || companyAddressField.getText().isBlank()) {

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Missing data");
            alert.setHeaderText("Please fill in all required fields.");
            alert.setContentText("Name, city and address are required.");
            alert.showAndWait();

            return;
        }

        company = new Company(
                companyId,
                companyNameField.getText(),
                companyCityField.getText(),
                companyAddressField.getText(),
                companyDescriptionArea.getText(),
                companyActiveCheckBox.isSelected()
        );

        Stage stage = (Stage) companySaveButton.getScene().getWindow();
        stage.close();
    }
    @FXML
    private void handleCancel() {

        Stage stage = (Stage) companyCancelButton.getScene().getWindow();
        stage.close();
    }
}
