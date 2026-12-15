package lt.petcare.android;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import lt.petcare.android.model.Company;

import java.util.List;

public class CompanyAdapter extends ArrayAdapter<Company> {

    public CompanyAdapter(Context context, List<Company> companies) {
        super(context, R.layout.company_unit_component, companies);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        // Pakartotinai panaudojame eilutę, kai vartotojas slenka per sąrašą.
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.company_unit_component, parent, false);
        }

        Company company = getItem(position);
        TextView name = convertView.findViewById(R.id.companyName);
        TextView code = convertView.findViewById(R.id.companyCode);
        TextView website = convertView.findViewById(R.id.companyWebsite);
        TextView description = convertView.findViewById(R.id.companyDescription);

        String companyName = company != null ? company.getName() : null;
        if (isEmpty(companyName) && company != null) {
            companyName = company.getUsername();
        }
        name.setText(isEmpty(companyName)
                ? getContext().getString(R.string.company_unnamed) : companyName);

        String companyCode = company != null ? company.getCompanyCode() : null;
        setOptionalText(code, isEmpty(companyCode) ? null
                : getContext().getString(R.string.company_code_format, companyCode));
        setOptionalText(website, company != null ? company.getWebsite() : null);
        setOptionalText(description, company != null ? company.getDescription() : null);

        return convertView;
    }

    private void setOptionalText(TextView view, String text) {
        // Paslepiame neužpildytą lauką ir atkuriame matomumą kitai kompanijai.
        view.setText(text);
        view.setVisibility(isEmpty(text) ? View.GONE : View.VISIBLE);
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
}
